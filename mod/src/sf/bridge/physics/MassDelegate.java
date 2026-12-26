package sf.bridge.physics;

/**
 * 质量委派：把方块属性折算成物理引擎能用的质量数值。
 *
 * <p>接入 Sable {@code MassTracker} 的口径是「每个方块给一个质量」，
 * 这里统一用「密度 × 体积 × 破损折减」估算，避免每处调用各算一遍：</p>
 * <pre>mass = density(hardness) × 1.0 m³ × massFactor(fracture) × hardness/3.2</pre>
 *
 * <p>后续若 Sable 侧已提供真实质量（MassData），以外部读数为准，
 * 本类只作为缺省值与回退路径。</p>
 */
public final class MassDelegate {

    /** 一个完整方块的体积（m³）。 */
    public static final float BLOCK_VOLUME = 1.0f;

    private MassDelegate() {
    }

    /** 完整方块质量（kg）。 */
    public static double massOf(float hardness) {
        return massOf(hardness, 0);
    }

    /** 带破损折减的方块质量（kg）。 */
    public static double massOf(float hardness, int fractureLevel) {
        float density = IrregularBlockProps.densityFor(hardness);
        float materialFactor = Math.max(0.2f, hardness / IrregularBlockProps.ROCK_HARDNESS);
        double raw = density * BLOCK_VOLUME * IrregularBlockProps.massFactor(fractureLevel) * materialFactor;
        // 单方块质量做上限约束，防止极端硬度把刚体求解器压爆。
        return Math.min(raw, 20000.0);
    }

    /** 一份小数材料对应的质量（kg），用于碎块刚体。 */
    public static double fragmentMass(float hardness, float amount) {
        return Math.max(0.05, massOf(hardness) * Math.max(0.0f, amount));
    }

    /**
     * 冲击能量（焦耳）。物理引擎 L2 碎块初速度的输入。
     */
    public static double impactEnergy(double mass, double speed) {
        return 0.5 * mass * speed * speed;
    }
}
