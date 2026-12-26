package sf.bridge.memory;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import sf.bridge.SFBridge;
import sf.bridge.entity.SFEntities;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * 19 章内存调度的游戏侧接线。
 *
 * <p>每 {@code sampleIntervalTicks}（默认 20 tick = 1 秒）采一次样，跑
 * {@link MemoryScheduler}，档位变化时打日志并把动作集合广播给其他子系统
 * （通过 {@link #activeActions()} 查询，不直接改别人状态）。</p>
 *
 * <p>采集口径：</p>
 * <ul>
 *   <li>heap_usage：JVM 已用 / 上限，必有；</li>
 *   <li>gc_pause_ratio：两次采样间 GC 耗时占比，由 MXBean 增量算出；</li>
 *   <li>entity_ratio：全服实体数 / 上限；</li>
 *   <li>memory_pressure / swap_growth / prefetch_ratio / cache_hit / fps_ratio：
 *       服务端拿不到，传 null 交给评分重新归一化（鸿蒙 PC 同理）。</li>
 * </ul>
 */
@EventBusSubscriber(modid = SFBridge.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class MemorySchedulerEvents {

    private static final MemoryScheduler SCHEDULER = new MemoryScheduler(MemorySchedulerConfig.defaults());
    private static final GcTracker GC = new GcTracker();

    private static int ticks;
    private static long lastTickNanos;
    private static double lastMspt;
    private static volatile MemorySchedulerDecision lastDecision;
    private static volatile Set<MemoryAction> active = EnumSet.noneOf(MemoryAction.class);
    private static volatile boolean bossFight;

    private MemorySchedulerEvents() {
    }

    public static MemoryScheduler scheduler() {
        return SCHEDULER;
    }

    public static MemorySchedulerDecision lastDecision() {
        return lastDecision;
    }

    public static Set<MemoryAction> activeActions() {
        return active;
    }

    public static boolean prefetchAllowed() {
        return !active.contains(MemoryAction.PREFETCH_OFF);
    }

    public static boolean bossExclusive() {
        return bossFight;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        long now = System.nanoTime();
        if (lastTickNanos != 0L) {
            lastMspt = (now - lastTickNanos) / 1_000_000.0;
        }
        lastTickNanos = now;

        if (++ticks % SCHEDULER.config().sampleIntervalTicks() != 0) {
            return;
        }
        MemoryMetrics metrics = sample(event.getServer());
        MemorySchedulerDecision decision = SCHEDULER.sample(metrics);
        lastDecision = decision;
        active = decision.actions();
        bossFight = decision.bossFight();
        if (decision.changed()) {
            System.out.println("[SFBridge][mem] 档位 " + decision.previousTier() + " → " + decision.tier()
                    + " 分数=" + String.format(java.util.Locale.ROOT, "%.2f", decision.score())
                    + " 动作=" + decision.actions()
                    + " 原因=" + decision.reasons());
        }
    }

    private static MemoryMetrics sample(MinecraftServer server) {
        Runtime rt = Runtime.getRuntime();
        long used = rt.totalMemory() - rt.freeMemory();
        double heap = rt.maxMemory() > 0 ? (double) used / (double) rt.maxMemory() : 0.0;

        Double gcRatio = GC.sampleAndRatio();
        Double entityRatio = null;
        boolean boss = false;
        try {
            long count = 0;
            for (ServerLevel level : server.getAllLevels()) {
                for (Entity entity : level.getEntities().getAll()) {
                    count++;
                    if (!boss && entity.getType() == SFEntities.GUARDIAN_TYPE) {
                        boss = true;
                    }
                }
            }
            double cap = SCHEDULER.config().entityCap();
            entityRatio = cap > 0 ? Math.min(1.0, count / cap) : null;
        } catch (Exception ignored) {
            // 拿不到就不给值，交给归一化
        }
        return new MemoryMetrics(heap, null, gcRatio, null, entityRatio, null, null, null, boss, false);
    }

    /** GC 停顿占比：两次采样之间 GC 时间增量 / 墙上时间增量。 */
    private static final class GcTracker {
        private long lastGcMillis = -1L;
        private long lastWallMillis = -1L;

        Double sampleAndRatio() {
            long gc = 0L;
            boolean any = false;
            for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
                long t = bean.getCollectionTime();
                if (t > 0) {
                    gc += t;
                    any = true;
                }
            }
            long wall = System.currentTimeMillis();
            if (!any) {
                return null;
            }
            Double ratio = null;
            if (lastGcMillis >= 0L && wall > lastWallMillis) {
                double gcDelta = gc - lastGcMillis;
                double wallDelta = wall - lastWallMillis;
                if (wallDelta > 0) {
                    ratio = Math.min(1.0, Math.max(0.0, gcDelta / wallDelta));
                }
            }
            lastGcMillis = gc;
            lastWallMillis = wall;
            return ratio;
        }
    }

    /** 调试用：把当前结论打成一行，便于 /sfbridge mem 之类的命令以后调用。 */
    public static String describe() {
        MemorySchedulerDecision d = lastDecision;
        if (d == null) {
            return "尚未采样";
        }
        return "tier=" + d.tier() + " score=" + String.format(java.util.Locale.ROOT, "%.2f", d.score())
                + " mspt=" + String.format(java.util.Locale.ROOT, "%.1f", lastMspt)
                + " boss=" + d.bossFight() + " actions=" + d.actions();
    }

    /** 便于外部（测试/命令）注入。 */
    static List<String> debugReasons() {
        MemorySchedulerDecision d = lastDecision;
        return d == null ? List.of() : d.reasons();
    }
}
