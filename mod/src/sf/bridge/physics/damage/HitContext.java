package sf.bridge.physics.damage;

/**
 * 一次命中发生时采集到的现场数据（11.7 L4「冲击估算」的原始输入）。
 *
 * @param horizontalSpeed 玩家水平速度（方块/刻，步行约 0.1，冲刺约 0.13）
 * @param verticalSpeed   玩家垂直速度（下落为正，腾空时明显增大）
 * @param toolHardness    手持物硬度（11.8：任意物品都有硬度，可为 0）
 * @param correctTool     是否使用了该方块对应的原版工具（11.9：不匹配则挖掘减速）
 * @param aimOffset       准星落点偏离方块中心的归一化距离（0 = 正中，1 = 边角）
 * @param playerHardness  玩家自身硬度（11.8：玩家也有硬度，可作徒手基准）
 */
public record HitContext(
        float horizontalSpeed,
        float verticalSpeed,
        float toolHardness,
        boolean correctTool,
        float aimOffset,
        float playerHardness) {

    /** 空手站立轻击的基准上下文，用于缺省兜底与单元自检。 */
    public static HitContext bareHand() {
        return new HitContext(0.0f, 0.0f, 0.0f, false, 0.5f, 1.0f);
    }

    /** 各分量做一次硬收敛，防止外部传入 NaN / 负数污染结算。 */
    public HitContext {
        horizontalSpeed = Math.max(0.0f, sanitize(horizontalSpeed));
        verticalSpeed = Math.max(0.0f, sanitize(verticalSpeed));
        toolHardness = Math.max(0.0f, sanitize(toolHardness));
        aimOffset = clamp01(aimOffset);
        playerHardness = Math.max(0.0f, sanitize(playerHardness));
    }

    private static float sanitize(float value) {
        return Float.isFinite(value) ? value : 0.0f;
    }

    private static float clamp01(float value) {
        float v = sanitize(value);
        return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v);
    }
}
