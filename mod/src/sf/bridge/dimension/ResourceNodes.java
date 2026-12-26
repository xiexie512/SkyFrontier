package sf.bridge.dimension;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import sf.bridge.block.ResourceNodeBlock;
import sf.bridge.block.SFBlocks;

import java.util.ArrayList;
import java.util.List;

/**
 * 18.5 资源点调度：门后世界每过一个游戏日（24000 tick），
 * 在玩家周围 48–128 格的新位置落 3 个资源点，并配 3–5 只守卫怪。
 *
 * <p>为什么记在 SavedData 里：需要一个「这个存档已经刷到第几天」的锚，
 * 否则区块卸载重载会让刷新时机乱掉。位置只留最近两天的，旧的不再追踪
 * （玩家没打掉也留着，不会凭空消失）。</p>
 */
public final class ResourceNodes {

    public static final SavedData.Factory<Data> FACTORY =
            new SavedData.Factory<>(Data::new, Data::load, DataFixTypes.LEVEL);

    private static final int PER_DAY = 3;
    private static final int GUARDS_MIN = 3;
    private static final int GUARDS_MAX = 5;

    private ResourceNodes() {
    }

    public static Data data(ServerLevel frontier) {
        return frontier.getDataStorage().computeIfAbsent(FACTORY, "sfbridge_frontier_nodes");
    }

    /** 供方块调用：滚一份产出（2–4 堆）。 */
    public static List<ItemStack> roll(net.minecraft.util.RandomSource random) {
        int piles = 2 + random.nextInt(3);
        List<ItemStack> out = new ArrayList<>(piles);
        for (int i = 0; i < piles; i++) {
            out.add(ResourceNodeBlock.sampleOne(random));
        }
        return out;
    }

    public static void markOpened(ServerLevel level, BlockPos pos) {
        Data data = data(level);
        data.open.add(pos.asLong());
        data.setDirty();
    }

    /**
     * 每次服务端 tick（100 tick 一次）调用：跨日就给每个在门后世界的玩家刷新的资源点。
     */
    public static void tick(ServerLevel level, long day) {
        Data data = data(level);
        if (day <= data.lastDay) {
            return;
        }
        data.lastDay = (int) day;
        for (ServerPlayer player : level.players()) {
            for (int i = 0; i < PER_DAY; i++) {
                placeOne(level, player, data);
            }
        }
        data.setDirty();
    }

    private static void placeOne(ServerLevel level, ServerPlayer player, Data data) {
        var random = level.random;
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int dist = 48 + random.nextInt(80);
            int x = player.getBlockX() + (int) Math.round(Math.cos(angle) * dist);
            int z = player.getBlockZ() + (int) Math.round(Math.sin(angle) * dist);
            level.getChunk(x >> 4, z >> 4);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (y <= level.getMinBuildHeight() + 8 || y >= level.getMaxBuildHeight() - 8) {
                continue;
            }
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.getBlockState(pos).isAir()
                    && !level.getBlockState(pos).canBeReplaced()) {
                continue;
            }
            // 水里与半空不落点
            if (!level.getFluidState(pos).isEmpty() || !level.getFluidState(pos.below()).isEmpty()) {
                continue;
            }
            if (level.getBlockState(pos.below()).isAir()) {
                level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            }
            level.setBlockAndUpdate(pos, SFBlocks.resourceNode());
            data.placed.add(pos.asLong());
            spawnGuards(level, pos, random);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,
                    x + 0.5, y + 1.0, z + 0.5, 30, 0.5, 0.8, 0.5, 0.02);
            return;
        }
    }

    private static void spawnGuards(ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        int count = GUARDS_MIN + random.nextInt(GUARDS_MAX - GUARDS_MIN + 1);
        for (int i = 0; i < count; i++) {
            boolean skeleton = random.nextBoolean();
            Mob mob = skeleton ? EntityType.SKELETON.create(level) : EntityType.ZOMBIE.create(level);
            if (mob == null) {
                continue;
            }
            double dx = (random.nextDouble() - 0.5) * 8;
            double dz = (random.nextDouble() - 0.5) * 8;
            mob.moveTo(pos.getX() + 0.5 + dx, pos.getY() + 1, pos.getZ() + 0.5 + dz,
                    random.nextFloat() * 360f, 0f);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
            mob.setPersistenceRequired();
            level.addFreshEntity(mob);
        }
    }

    /** 已放置的资源点（最近两天）。 */
    public static final class Data extends SavedData {

        private int lastDay = -1;
        private final List<Long> placed = new ArrayList<>();
        private final List<Long> open = new ArrayList<>();

        public static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data data = new Data();
            data.lastDay = tag.getInt("LastDay");
            ListTag p = tag.getList("Placed", Tag.TAG_LONG);
            for (int i = 0; i < p.size(); i++) {
                data.placed.add(((net.minecraft.nbt.LongTag) p.get(i)).getAsLong());
            }
            ListTag o = tag.getList("Open", Tag.TAG_LONG);
            for (int i = 0; i < o.size(); i++) {
                data.open.add(((net.minecraft.nbt.LongTag) o.get(i)).getAsLong());
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("LastDay", lastDay);
            ListTag p = new ListTag();
            placed.forEach(v -> p.add(net.minecraft.nbt.LongTag.valueOf(v)));
            tag.put("Placed", p);
            ListTag o = new ListTag();
            open.forEach(v -> o.add(net.minecraft.nbt.LongTag.valueOf(v)));
            tag.put("Open", o);
            return tag;
        }

        public int lastDay() {
            return lastDay;
        }

        public int placedCount() {
            return placed.size();
        }

        public int openCount() {
            return open.size();
        }
    }
}
