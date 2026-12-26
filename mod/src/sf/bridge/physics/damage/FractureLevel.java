package sf.bridge.physics.damage;

/**
 * 方块破损等级（对应 11.7 / 11.8 口径的 0..4 级）。
 *
 * <p>WHOLE 为完整方块，CRUMBLING 为接近脱落。等级既写进方块状态
 * （用于形状与碰撞箱），也作为伤害结算的输入，保证「同一方块多次命中逐级变化」。</p>
 */
public enum FractureLevel {

    /** 完整。 */
    WHOLE(0, 1.00f),
    /** 轻微裂纹。 */
    LIGHT(1, 0.92f),
    /** 明显开裂。 */
    CRACKED(2, 0.80f),
    /** 大面积破损。 */
    HEAVY(3, 0.65f),
    /** 濒临脱落。 */
    CRUMBLING(4, 0.45f);

    private final int index;
    private final float strengthFactor;

    FractureLevel(int index, float strengthFactor) {
        this.index = index;
        this.strengthFactor = strengthFactor;
    }

    public int index() {
        return index;
    }

    /** 剩余结构强度系数，用于二次命中时的有效硬度折减。 */
    public float strengthFactor() {
        return strengthFactor;
    }

    /** 越界自动收敛到 0..4，避免坏数据把状态机打崩。 */
    public static FractureLevel byIndex(int index) {
        FractureLevel[] all = values();
        if (index <= 0) {
            return WHOLE;
        }
        if (index >= all.length) {
            return CRUMBLING;
        }
        return all[index];
    }

    /** 升一级，到顶不再变化。 */
    public FractureLevel worsen() {
        return byIndex(index + 1);
    }

    /** 直接跳到指定等级，只升不降。 */
    public FractureLevel raiseTo(int target) {
        return byIndex(Math.max(index, target));
    }
}
