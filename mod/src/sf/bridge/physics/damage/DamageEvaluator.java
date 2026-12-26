package sf.bridge.physics.damage;

/**
 * 破损评估器（11.7 L4 冲击估算 + 11.8 硬度差 + 11.9 工具匹配）。
 *
 * <p>核心公式（权重为可调占位，后续按真机采集校准）：</p>
 * <pre>
 * impact = BASE_IMPACT
 *        + 水平速度 × K_SPEED
 *        + 下落速度 × K_FALL
 *        + 硬度差（手持 − 有效方块硬度）× K_HARDNESS
 *        + 准星偏移 × K_OFFSET
 *        + 动能补偿 √(0.5·m·v² / 4000)
 * impact ×= (1 + 脆性 × 0.25) × (1 − 韧性 × 0.20)
 * impact ×= 工具匹配 ? 1.0 : 0.72
 * </pre>
 *
 * <p>阈值：impact &lt; 0.55 只加裂纹；0.55..0.80 脱落；≥ 0.80 碎裂 2..5 块。
 * 所有输出只依赖输入，同一个 {@code positionSeed} 与同一输入必得同一结果。</p>
 */
public final class DamageEvaluator {

    // —— 冲击权重（占位值，云端已用真实数据校准过一轮，本地可按帧率与手感复核） ——
    public static final float BASE_IMPACT = 0.15f;
    public static final float K_SPEED = 0.04f;
    public static final float K_FALL = 0.06f;
    public static final float K_HARDNESS = 0.12f;
    public static final float K_OFFSET = 0.10f;

    /** 脱落阈值。 */
    public static final float DISLODGE_THRESHOLD = 0.55f;
    /** 碎裂阈值。 */
    public static final float BREAK_THRESHOLD = 0.80f;

    /** 不使用对应原版工具时的冲击折减（11.9 挖掘减速）。 */
    public static final float WRONG_TOOL_FACTOR = 0.72f;
    /** 手持硬度不足时只算普通挖掘。 */
    public static final float UNDER_HARDNESS_FACTOR = 0.55f;

    private DamageEvaluator() {
    }

    public static DamageResult evaluate(DamageInput input) {
        if (input.protectedBlock()) {
            return rejected(input, "保护方块，拒绝破坏");
        }

        HitContext hit = input.hit();
        FractureLevel level = FractureLevel.byIndex(input.currentFracture());
        float effectiveHardness = input.blockHardness() * level.strengthFactor();
        if (effectiveHardness <= 0.0f) {
            effectiveHardness = 0.01f;
        }

        float hardnessDelta = hit.toolHardness() - effectiveHardness;
        boolean enoughHardness = hardnessDelta >= 0.0f;

        float impact = BASE_IMPACT
                + hit.horizontalSpeed() * K_SPEED
                + hit.verticalSpeed() * K_FALL
                + hardnessDelta * K_HARDNESS
                + hit.aimOffset() * K_OFFSET;

        // 动能补偿：质量与速度都参与，开方压缩数量级，避免重方块一动就碎。
        double energy = 0.5 * input.mass() * square(hit.horizontalSpeed() + hit.verticalSpeed());
        impact += (float) Math.sqrt(Math.max(0.0, energy) / 4000.0) * 0.10f;

        // 脆性抬高、韧性压低。
        impact *= 1.0f + input.brittleness() * 0.25f;
        impact *= 1.0f - input.toughness() * 0.20f;

        if (!hit.correctTool()) {
            impact *= WRONG_TOOL_FACTOR;
        }
        if (!enoughHardness) {
            impact *= UNDER_HARDNESS_FACTOR;
        }

        impact = clamp01(impact);
        long crackSeed = mix(input.positionSeed(), input.currentFracture(), impact);

        String note = enoughHardness ? "硬度足够" : "手持硬度不足，按普通挖掘结算";

        if (impact < DISLODGE_THRESHOLD) {
            int next = level.worsen().index();
            return new DamageResult(DamageResult.Outcome.CRACK, impact, next, 0,
                    fragmentAmount(level, input) * 0.0f, crackSeed, note);
        }
        if (impact < BREAK_THRESHOLD) {
            // 脱落：整体变成一份小数材料，不做多块分割。
            float material = fragmentAmount(level.worsen(), input);
            return new DamageResult(DamageResult.Outcome.DISLODGE, impact, 4, 1,
                    material, crackSeed, note + "；整体脱落");
        }
        int fragments = 2 + (int) ((impact - BREAK_THRESHOLD) / 0.05f);
        fragments = Math.max(2, Math.min(5, fragments));
        float material = fragmentAmount(level.worsen(), input);
        return new DamageResult(DamageResult.Outcome.BREAK, impact, 4, fragments,
                material, crackSeed, note + "；碎裂 " + fragments + " 块");
    }

    /**
     * 小数材料量：方块被破坏后玩家背包里得到的是「材料量」而非整块。
     * 完整方块约 1.0，越破损越少，并随硬度轻微折算。
     */
    public static float fragmentAmount(FractureLevel level, DamageInput input) {
        float base = 0.75f + 0.25f * level.strengthFactor();
        float hardnessBias = 1.0f - Math.min(0.25f, input.blockHardness() * 0.03f);
        return Math.max(0.15f, base * hardnessBias);
    }

    /** 同输入恒定：位置、等级、冲击量化后混合。 */
    public static long mix(long positionSeed, int fracture, float impact) {
        long h = positionSeed * 0x9E3779B97F4A7C15L;
        h ^= (long) fracture * 0xC2B2AE3D27D4EB4FL;
        h ^= ((long) (impact * 10000.0f)) * 0x165667B19E3779F9L;
        h ^= (h >>> 29);
        h *= 0xBF58476D1CE4E5B9L;
        h ^= (h >>> 32);
        return h;
    }

    private static DamageResult rejected(DamageInput input, String note) {
        return new DamageResult(DamageResult.Outcome.REJECTED, 0.0f,
                input.currentFracture(), 0, 0.0f,
                mix(input.positionSeed(), input.currentFracture(), 0.0f), note);
    }

    private static float clamp01(float value) {
        if (!Float.isFinite(value)) {
            return 0.0f;
        }
        return value < 0.0f ? 0.0f : (value > 1.0f ? 1.0f : value);
    }

    private static double square(double v) {
        return v * v;
    }
}
