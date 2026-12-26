package sf.bridge.physics.bond;

import java.util.List;

/**
 * 黏合重算器（11.12）：把多份小数材料用黏合剂合成一份。
 *
 * <pre>
 * total        = Σ amount
 * base         = Σ(amount × hardness) / total
 * rawBond      = base × 黏合剂硬度保留率
 * sizePenalty  = clamp(1 − total / 4, 0.72, 1)
 * damagePenalty= clamp(1 − 平均破损 × 0.12, 0.70, 1)
 * 结果硬度      = rawBond × sizePenalty × damagePenalty
 * 结果韧性      = clamp(黏合剂韧性 × (1 + total × 0.05), 0, 1)
 * </pre>
 *
 * <p>三条约束：① 合成后的硬度一定低于原本最硬的那份材料；
 * ② 一次黏合的材料越多，单块越软（sizePenalty）；
 * ③ 越破的材料合成后越软（damagePenalty）。</p>
 */
public final class BondEvaluator {

    /** 单次黏合的材料量上限，超过后不再收益，只增加固化时间。 */
    public static final float MAX_BATCH = 4.0f;
    /** 低于该材料量视为空手，无法黏合。 */
    public static final float MIN_TOTAL = 0.05f;

    private BondEvaluator() {
    }

    public static BondResult evaluate(List<BondFragment> fragments, BinderType binder) {
        if (binder == null) {
            return BondResult.failure("缺少黏合材料");
        }
        if (fragments == null || fragments.isEmpty()) {
            return BondResult.failure("没有可黏合的材料");
        }

        float total = 0.0f;
        float weighted = 0.0f;
        float fractureSum = 0.0f;
        float hardest = 0.0f;
        for (BondFragment fragment : fragments) {
            if (fragment == null || fragment.amount() <= 0.0f) {
                continue;
            }
            total += fragment.amount();
            weighted += fragment.amount() * fragment.hardness();
            fractureSum += fragment.amount() * fragment.fracture();
            hardest = Math.max(hardest, fragment.hardness());
        }
        if (total < MIN_TOTAL) {
            return BondResult.failure("材料量不足");
        }

        float base = weighted / total;
        float rawBond = base * binder.hardnessRetention();
        float sizePenalty = clamp(1.0f - total / MAX_BATCH, 0.72f, 1.0f);
        float avgFracture = fractureSum / total;
        float damagePenalty = clamp(1.0f - avgFracture * 0.12f, 0.70f, 1.0f);

        float resultHardness = rawBond * sizePenalty * damagePenalty;
        // 硬约束：合成后不得高于原本最硬成分，避免「黏一下变强」。
        resultHardness = Math.min(resultHardness, Math.max(0.0f, hardest * binder.hardnessRetention()));

        float resultToughness = clamp(binder.toughnessFactor() * (1.0f + total * 0.05f), 0.0f, 1.0f);
        int cureTicks = binder.cureTicks() + (int) Math.max(0.0f, total - 1.0f) * 10;

        String note = String.format(java.util.Locale.ROOT,
                "合计 %.2f 份，平均硬度 %.2f，合成硬度 %.2f，韧性 %.2f",
                total, base, resultHardness, resultToughness);

        return new BondResult(true, total, resultHardness, resultToughness,
                binder, cureTicks, note);
    }

    private static float clamp(float value, float min, float max) {
        if (!Float.isFinite(value)) {
            return min;
        }
        return value < min ? min : (value > max ? max : value);
    }
}
