package sf.bridge.memory;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import sf.bridge.SFBridge;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 19.4 热区 / 温区 / 冷区的实际接线（可开关）。
 *
 * <p>口径：</p>
 * <ul>
 *   <li><b>热区</b>：玩家脚下 9×9 区块（半径 4），照常计算；Boss 战期间收成 3×3；</li>
 *   <li><b>温区</b>：热区外再 2 圈，只挂预读 ticket，不参与实体 tick ——
 *       这就是「预测需要的资源、提前从 SSD 读」的落点；</li>
 *   <li><b>冷区</b>：上一轮在温/热区、这一轮不再需要的区块。把它们的位置写进
 *       {@code sfbridge_cold_index}（随存档落盘，即 SSD 侧索引），并按节流触发一次
 *       全量区块落盘，把冷数据真正写回区域文件。</li>
 * </ul>
 *
 * <p><b>驱逐口径</b>：不退票就永远进不了卸载流程，所以这里显式记账——
 * 温区票据是我们挂的，凡是本轮不再需要的（掉出热/温区、温区圈数收成 0、
 * 预读被关掉、系统被关掉），都按 {@code distanceManager.removeTicket} 撤回。
 * 票撤光后由原版 {@code ChunkMap} 自己把区块排队卸载，不需要 Mixin。</p>
 *
 * <p><b>边界</b>：仍然不去抢 {@code ChunkMap} 的私有卸载队列，
 * 我们能控的是「谁被提前读进来」和「票什么时候撤」，也就是内存峰值的入场券。</p>
 */
@EventBusSubscriber(modid = SFBridge.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class ColdZone {

    /** 热区半径（4 → 9×9）。 */
    public static final int HOT_RADIUS = 4;
    /** Boss 战热区半径（1 → 3×3）。 */
    public static final int COMBAT_RADIUS = 1;
    /** 温区圈数。 */
    public static final int WARM_RINGS = 2;

    private static final int INTERVAL = 200;          // 10 秒扫一次
    private static final int SAVE_THROTTLE = 6000;    // 5 分钟最多刷一次盘

    private static final TicketType<ChunkPos> WARM_TICKET =
            TicketType.create("sfbridge_warm", (a, b) -> Long.compare(a.toLong(), b.toLong()));

    private static final Map<net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>, Set<Long>> LAST =
            new HashMap<>();

    /** 本进程替每个维度挂过的温区票据，退票时按这份账来（不猜、不重复加）。 */
    private static final Map<net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level>, Set<Long>> ISSUED =
            new HashMap<>();

    private static int ticks;
    private static int ticksSinceSave;
    private static boolean enabled = true;

    private ColdZone() {
    }

    public static boolean enabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    /** 供 /sfmem off 之类的外部开关调用：关掉时立即退票，不等下一轮扫描。 */
    public static void setEnabled(boolean value, MinecraftServer server) {
        enabled = value;
        if (!value && server != null) {
            releaseAll(server);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ticksSinceSave++;
        if (++ticks % INTERVAL != 0) {
            return;
        }
        if (!enabled) {
            return;
        }
        int hotRadius = MemorySchedulerEvents.bossExclusive() ? COMBAT_RADIUS : HOT_RADIUS;
        int warmRings = MemorySchedulerEvents.activeActions().contains(MemoryAction.WARM_RING_SHRINK) ? 0 : WARM_RINGS;
        for (ServerLevel level : event.getServer().getAllLevels()) {
            sweep(level, hotRadius, warmRings);
        }
    }

    private static void sweep(ServerLevel level, int hotRadius, int warmRings) {
        if (level.players().isEmpty()) {
            return;
        }
        Set<Long> hot = new HashSet<>();
        Set<Long> warm = new HashSet<>();
        for (var player : level.players()) {
            int px = player.getBlockX() >> 4;
            int pz = player.getBlockZ() >> 4;
            for (int dx = -hotRadius; dx <= hotRadius; dx++) {
                for (int dz = -hotRadius; dz <= hotRadius; dz++) {
                    hot.add(ChunkPos.asLong(px + dx, pz + dz));
                }
            }
            int outer = hotRadius + warmRings;
            for (int dx = -outer; dx <= outer; dx++) {
                for (int dz = -outer; dz <= outer; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) <= hotRadius) {
                        continue;
                    }
                    long key = ChunkPos.asLong(px + dx, pz + dz);
                    warm.add(key);
                }
            }
        }

        // 温区预读：只挂票据，让区块在天黑前就读进内存；同一区块不重复加票
        var distanceManager = level.getChunkSource().chunkMap.getDistanceManager();
        Set<Long> issued = ISSUED.computeIfAbsent(level.dimension(), k -> new HashSet<>());
        if (MemorySchedulerEvents.prefetchAllowed()) {
            for (long key : warm) {
                if (hot.contains(key) || !issued.add(key)) {
                    continue;
                }
                distanceManager.addTicket(WARM_TICKET, new ChunkPos(key), 1, new ChunkPos(key));
            }
        }

        // 驱逐：把已经不需要的温区票据撤掉，票掉光后原版自己排队卸载这些区块
        if (!issued.isEmpty()) {
            Set<Long> drop = new HashSet<>(issued);
            drop.removeAll(nowNeededWarm(hot, warm, MemorySchedulerEvents.prefetchAllowed()));
            for (long key : drop) {
                issued.remove(key);
                distanceManager.removeTicket(WARM_TICKET, new ChunkPos(key), 1, new ChunkPos(key));
            }
        }

        Set<Long> previous = LAST.getOrDefault(level.dimension(), Set.of());
        Set<Long> nowNeeded = new HashSet<>(hot);
        nowNeeded.addAll(warm);
        Set<Long> becomingCold = new HashSet<>(previous);
        becomingCold.removeAll(nowNeeded);
        LAST.put(level.dimension(), nowNeeded);

        ColdIndex index = level.getDataStorage().computeIfAbsent(ColdIndex.FACTORY, "sfbridge_cold_index");
        index.record(level.dimension().location().toString(), becomingCold);

        // 冷区落盘：节流，避免每 10 秒全量写盘
        if (!becomingCold.isEmpty() && ticksSinceSave >= SAVE_THROTTLE) {
            ticksSinceSave = 0;
            level.getChunkSource().save(true);
            index.setDirty();
        }
    }

    /** 本轮之后应当继续持有温区票据的区块（热区永远不需要票据，我们不给热区加票）。 */
    private static Set<Long> nowNeededWarm(Set<Long> hot, Set<Long> warm, boolean prefetch) {
        if (!prefetch) {
            return Set.of();
        }
        Set<Long> keep = new HashSet<>(warm);
        keep.removeAll(hot);
        return keep;
    }

    /** 系统被关掉或换维度时，把手上所有温区票据一次性退回。 */
    public static void releaseAll(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            Set<Long> issued = ISSUED.remove(level.dimension());
            if (issued == null || issued.isEmpty()) {
                continue;
            }
            var distanceManager = level.getChunkSource().chunkMap.getDistanceManager();
            for (long key : issued) {
                distanceManager.removeTicket(WARM_TICKET, new ChunkPos(key), 1, new ChunkPos(key));
            }
        }
    }

    /** 冷区索引：随存档落盘，记录哪些区块被判定过冷（SSD 侧清单）。 */
    public static final class ColdIndex extends SavedData {

        public static final SavedData.Factory<ColdIndex> FACTORY =
                new SavedData.Factory<>(ColdIndex::new, ColdIndex::load, DataFixTypes.LEVEL);

        private final Map<String, Set<Long>> cold = new HashMap<>();

        public static ColdIndex load(CompoundTag tag, HolderLookup.Provider registries) {
            ColdIndex index = new ColdIndex();
            ListTag dims = tag.getList("Dims", Tag.TAG_COMPOUND);
            for (int i = 0; i < dims.size(); i++) {
                CompoundTag dim = dims.getCompound(i);
                String name = dim.getString("Name");
                Set<Long> keys = new HashSet<>();
                ListTag list = dim.getList("Chunks", Tag.TAG_LONG);
                for (int j = 0; j < list.size(); j++) {
                    keys.add(((net.minecraft.nbt.LongTag) list.get(j)).getAsLong());
                }
                index.cold.put(name, keys);
            }
            return index;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            ListTag dims = new ListTag();
            cold.forEach((name, keys) -> {
                CompoundTag dim = new CompoundTag();
                dim.putString("Name", name);
                ListTag list = new ListTag();
                keys.forEach(k -> list.add(net.minecraft.nbt.LongTag.valueOf(k)));
                dim.put("Chunks", list);
                dims.add(dim);
            });
            tag.put("Dims", dims);
            return tag;
        }

        public void record(String dimension, Set<Long> keys) {
            if (keys.isEmpty()) {
                return;
            }
            cold.computeIfAbsent(dimension, k -> new HashSet<>()).addAll(keys);
            setDirty();
        }

        public int size(String dimension) {
            return cold.getOrDefault(dimension, Set.of()).size();
        }
    }
}
