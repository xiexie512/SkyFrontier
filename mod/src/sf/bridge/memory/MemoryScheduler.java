package sf.bridge.memory;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * 19.3 纯函数评分 + 迟滞状态机（无游戏依赖，可离线单测）。
 *
 * <p>权重（v2）：heap 0.18、memory_pressure 0.18、gc_pause 0.24、swap_growth 0.20、
 * entity_ratio 0.10、prefetch_ratio 0.10；再加 0.05·(1−cache_hit)、
 * FPS 低于目标 0.7 时 0.08·(1−fps_ratio)，结果裁到 [0,1]。</p>
 *
 * <p>缺项重新归一化：拿不到的指标直接不进分母，不让 0 值把分数压低。</p>
 *
 * <p>状态机：升级立即生效、可跳级；降级每次只降一级，
 * 且要连续 N 个采样点都低于「目标下界 − margin」才动。</p>
 */
public final class MemoryScheduler {

    private final MemorySchedulerConfig config;
    private MemoryTier tier = MemoryTier.STABLE;
    private int belowStreak;
    private double lastScore;

    public MemoryScheduler(MemorySchedulerConfig config) {
        this.config = config;
    }

    public MemorySchedulerConfig config() {
        return config;
    }

    public MemoryTier tier() {
        return tier;
    }

    public double lastScore() {
        return lastScore;
    }

    public synchronized MemorySchedulerDecision sample(MemoryMetrics m) {
        double score = score(m);
        lastScore = score;
        MemoryTier computed = tierFor(score);
        MemoryTier previous = tier;
        List<String> reasons = new ArrayList<>();

        if (computed.ordinal() > tier.ordinal()) {
            // 升级：立即、可跳级
            tier = computed;
            belowStreak = 0;
            reasons.add("升级 " + previous + "→" + tier + "（分数 " + round(score) + "）");
        } else if (computed.ordinal() < tier.ordinal()) {
            // 降级：只降一级，且需要连续迟滞
            MemoryTier target = MemoryTier.values()[tier.ordinal() - 1];
            double lowerBound = lowerBoundOf(target);
            if (score < lowerBound - config.downgradeMargin()) {
                belowStreak++;
                if (belowStreak >= config.downgradeHysteresis()) {
                    tier = target;
                    belowStreak = 0;
                    reasons.add("降级 " + previous + "→" + tier
                            + "（连续 " + config.downgradeHysteresis() + " 次低于 " + round(lowerBound - config.downgradeMargin()) + "）");
                } else {
                    reasons.add("降级观察中 " + belowStreak + "/" + config.downgradeHysteresis());
                }
            } else {
                belowStreak = 0;
            }
        } else {
            belowStreak = 0;
        }

        Set<MemoryAction> actions = plan(tier, m.bossFight());
        if (m.bossFight()) {
            reasons.add("BOSS_COMBAT：保留战斗数据，非战斗后台延后");
        }
        if (m.activeDialog()) {
            reasons.add("对话中：任务/对话上下文受保护不淘汰");
        }
        return new MemorySchedulerDecision(tier, previous, score, config.ramClass(), m.bossFight(), actions, reasons);
    }

    /** 评分本体（19.3）：缺项不进分母，其余权重重新归一化。 */
    public double score(MemoryMetrics m) {
        double weighted = 0.0;
        double weightSum = 0.0;

        weighted += acc(m.heapUsage(), 0.18);
        weightSum += wsum(m.heapUsage(), 0.18);
        weighted += acc(m.memoryPressure(), 0.18);
        weightSum += wsum(m.memoryPressure(), 0.18);
        weighted += acc(m.gcPauseRatio(), 0.24);
        weightSum += wsum(m.gcPauseRatio(), 0.24);
        weighted += acc(m.swapGrowth(), 0.20);
        weightSum += wsum(m.swapGrowth(), 0.20);
        weighted += acc(m.entityRatio(), 0.10);
        weightSum += wsum(m.entityRatio(), 0.10);
        weighted += acc(m.prefetchRatio(), 0.10);
        weightSum += wsum(m.prefetchRatio(), 0.10);

        double score = weightSum <= 0.0 ? 0.0 : weighted / weightSum;
        if (m.cacheHit() != null) {
            score += 0.05 * (1.0 - clamp01(m.cacheHit()));
        }
        if (m.fpsRatio() != null && m.fpsRatio() < 0.7) {
            score += 0.08 * (1.0 - clamp01(m.fpsRatio()));
        }
        return clamp01(score);
    }

    private static double acc(Double value, double weight) {
        return value == null ? 0.0 : clamp01(value) * weight;
    }

    private static double wsum(Double value, double weight) {
        return value == null ? 0.0 : weight;
    }

    public MemoryTier tierFor(double score) {
        double[] t = config.thresholds(config.ramClass());
        if (score >= t[2]) {
            return MemoryTier.CRITICAL;
        }
        if (score >= t[1]) {
            return MemoryTier.HIGH;
        }
        if (score >= t[0]) {
            return MemoryTier.ELEVATED;
        }
        return MemoryTier.STABLE;
    }

    private double lowerBoundOf(MemoryTier target) {
        double[] t = config.thresholds(config.ramClass());
        return switch (target) {
            case STABLE -> 0.0;
            case ELEVATED -> t[0];
            case HIGH -> t[1];
            case CRITICAL -> t[2];
        };
    }

    /** 19.5 动作表：档位 → 动作，Boss 战另加战斗独占。 */
    public static Set<MemoryAction> plan(MemoryTier tier, boolean bossFight) {
        Set<MemoryAction> actions = EnumSet.noneOf(MemoryAction.class);
        if (tier.isAtLeast(MemoryTier.ELEVATED)) {
            actions.add(MemoryAction.PREFETCH_OFF);
            actions.add(MemoryAction.DISTANT_AI_PAUSE);
            actions.add(MemoryAction.HISTORY_CACHE_TRIM);
        }
        if (tier.isAtLeast(MemoryTier.HIGH)) {
            actions.add(MemoryAction.VIEW_DISTANCE_DOWN);
            actions.add(MemoryAction.ENTITY_DISTANCE_DOWN);
            actions.add(MemoryAction.WARM_RING_SHRINK);
        }
        if (tier.isAtLeast(MemoryTier.CRITICAL)) {
            actions.add(MemoryAction.NON_COMBAT_COMPANION_PAUSE);
            actions.add(MemoryAction.RESOURCE_RESPAWN_PAUSE);
            actions.add(MemoryAction.DAILY_QUEST_PAUSE);
            actions.add(MemoryAction.PARTICLES_OFF);
        }
        if (bossFight) {
            // Boss 战：热区收缩为核心区，且绝不动战斗数据（19.5）
            actions.add(MemoryAction.COMBAT_CORE_KEEP);
            actions.add(MemoryAction.COMBAT_RESUME_DELAY);
            actions.remove(MemoryAction.NON_COMBAT_COMPANION_PAUSE);
        }
        return actions;
    }

    private static double clamp01(double v) {
        if (Double.isNaN(v)) {
            return 0.0;
        }
        return v < 0.0 ? 0.0 : Math.min(v, 1.0);
    }

    private static String round(double v) {
        return String.format(java.util.Locale.ROOT, "%.2f", v);
    }
}
