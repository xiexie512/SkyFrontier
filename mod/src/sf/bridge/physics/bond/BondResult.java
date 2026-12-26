package sf.bridge.physics.bond;

/**
 * 黏合结果（11.12）：合成后的总材料量、硬度、韧性与所需固化时间。
 *
 * @param success        是否成功（材料为空、材料量不足时失败）
 * @param totalMaterial  合成后的总材料量（可大于 1，整数与小数不拆开）
 * @param resultHardness 合成后的硬度（必然低于最硬成分的原始硬度）
 * @param resultToughness 合成后的韧性 0..1
 * @param binder         使用的黏合材料
 * @param cureTicks      固化刻数
 * @param note           说明，便于调试与提示文本
 */
public record BondResult(
        boolean success,
        float totalMaterial,
        float resultHardness,
        float resultToughness,
        BinderType binder,
        int cureTicks,
        String note) {

    public static BondResult failure(String note) {
        return new BondResult(false, 0.0f, 0.0f, 0.0f, null, 0, note);
    }
}
