import sf.bridge.memory.*;

/** 19 章内存调度纯算法自测：不需要游戏，直接跑。 */
public final class SfSchedulerSelfTest {

    private static int pass;
    private static int fail;

    public static void main(String[] args) {
        MemoryScheduler s = new MemoryScheduler(MemorySchedulerConfig.defaults());

        // 1. 全缺项 → 0 分
        check("NaN 输入当 0", s.score(MemoryMetrics.ofHeap(Double.NaN)) == 0.0);
        check("全缺项得 0（显式 null）", s.score(new MemoryMetrics(null, null, null, null, null, null, null, null, false, false)) == 0.0);

        // 2. 单指标归一化：只有 heap=0.5 → 0.5
        near("单指标归一化", 0.5, s.score(MemoryMetrics.ofHeap(0.5)));

        // 3. heap=1.0 → 1.0
        near("满堆 1.0", 1.0, s.score(MemoryMetrics.ofHeap(1.0)));

        // 4. 缺项重新归一化而不是被 0 拉低：heap 0.8 + gc 0.4 → (0.8*0.18+0.4*0.24)/0.42
        double expect = (0.8 * 0.18 + 0.4 * 0.24) / (0.18 + 0.24);
        near("缺项归一化", expect, s.score(new MemoryMetrics(0.8, null, 0.4, null, null, null, null, null, false, false)));

        // 5. 缓存命中惩罚
        double base = s.score(MemoryMetrics.ofHeap(0.5));
        double withCache = s.score(new MemoryMetrics(0.5, null, null, null, null, null, 0.0, null, false, false));
        check("缓存全 miss 加分", withCache > base);

        // 6. FPS 低于 0.7 才加分
        double fpsLow = s.score(new MemoryMetrics(0.5, null, null, null, null, null, null, 0.3, false, false));
        double fpsHigh = s.score(new MemoryMetrics(0.5, null, null, null, null, null, null, 0.9, false, false));
        check("低 FPS 加分", fpsLow > fpsHigh);

        // 7. 档位阈值（standard 0.40/0.60/0.80）
        check("0.39→STABLE", s.tierFor(0.39) == MemoryTier.STABLE);
        check("0.40→ELEVATED", s.tierFor(0.40) == MemoryTier.ELEVATED);
        check("0.60→HIGH", s.tierFor(0.60) == MemoryTier.HIGH);
        check("0.80→CRITICAL", s.tierFor(0.80) == MemoryTier.CRITICAL);

        // 8. 升级立即、可跳级
        MemoryScheduler up = new MemoryScheduler(MemorySchedulerConfig.defaults());
        MemorySchedulerDecision d1 = up.sample(MemoryMetrics.ofHeap(0.95));
        check("STABLE 直接跳 CRITICAL", d1.tier() == MemoryTier.CRITICAL && d1.changed());

        // 9. 降级迟滞：3 个采样点后只降一级
        MemoryScheduler down = new MemoryScheduler(MemorySchedulerConfig.defaults());
        down.sample(MemoryMetrics.ofHeap(0.95)); // CRITICAL
        MemoryTier after1 = down.sample(MemoryMetrics.ofHeap(0.10)).tier();
        MemoryTier after2 = down.sample(MemoryMetrics.ofHeap(0.10)).tier();
        MemorySchedulerDecision d3 = down.sample(MemoryMetrics.ofHeap(0.10));
        check("第 1-2 次仍 CRITICAL", after1 == MemoryTier.CRITICAL && after2 == MemoryTier.CRITICAL);
        check("第 3 次降一级到 HIGH", d3.tier() == MemoryTier.HIGH);

        // 10. 迟滞期间分数回升会重置计数
        MemoryScheduler reset = new MemoryScheduler(MemorySchedulerConfig.defaults());
        reset.sample(MemoryMetrics.ofHeap(0.95));
        reset.sample(MemoryMetrics.ofHeap(0.10));
        reset.sample(MemoryMetrics.ofHeap(0.95)); // 重置
        reset.sample(MemoryMetrics.ofHeap(0.10));
        check("回升重置计数", reset.tier() == MemoryTier.CRITICAL);

        // 11. Boss 战动作表：保留战斗、去掉非战斗同伴暂停
        var bossPlan = MemoryScheduler.plan(MemoryTier.CRITICAL, true);
        check("Boss 战保留核心区", bossPlan.contains(MemoryAction.COMBAT_CORE_KEEP));
        check("Boss 战挂恢复延迟", bossPlan.contains(MemoryAction.COMBAT_RESUME_DELAY));
        check("Boss 战不暂停同伴", !bossPlan.contains(MemoryAction.NON_COMBAT_COMPANION_PAUSE));

        // 12. 非 Boss 的 CRITICAL 动作齐全
        var critPlan = MemoryScheduler.plan(MemoryTier.CRITICAL, false);
        check("CRITICAL 关预取", critPlan.contains(MemoryAction.PREFETCH_OFF));
        check("CRITICAL 关粒子", critPlan.contains(MemoryAction.PARTICLES_OFF));
        check("CRITICAL 停每日任务", critPlan.contains(MemoryAction.DAILY_QUEST_PAUSE));

        // 13. STABLE 不动任何东西
        check("STABLE 无动作", MemoryScheduler.plan(MemoryTier.STABLE, false).isEmpty());

        // 14. 阈值裁剪
        check("分数上限裁剪", s.score(MemoryMetrics.ofHeap(2.0)) <= 1.0);
        check("分数下限裁剪", s.score(MemoryMetrics.ofHeap(-1.0)) >= 0.0);

        System.out.println("---- 通过 " + pass + " / 失败 " + fail + " ----");
        if (fail > 0) {
            System.exit(1);
        }
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            pass++;
            System.out.println("PASS " + name);
        } else {
            fail++;
            System.out.println("FAIL " + name);
        }
    }

    private static void near(String name, double expect, double actual) {
        check(name + "（期望 " + String.format(java.util.Locale.ROOT, "%.3f", expect)
                + " 实际 " + String.format(java.util.Locale.ROOT, "%.3f", actual) + "）",
                Math.abs(expect - actual) < 1e-6);
    }
}
