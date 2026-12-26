package sf.bridge.physics.damage;

/**
 * 破损评估输出：命中结论 + 新的破损等级 + 碎块数量 + 稳定裂纹种子。
 *
 * @param outcome       结论
 * @param impact        归一化冲击强度 0..1（写入调试 HUD 与日志）
 * @param newFracture   结算后的破损等级 0..4
 * @param fragmentCount 本次产出的碎块数量（0 表示不产生碎块）
 * @param fragmentMaterial 本次产出碎块携带的材料量（小数材料，11.8）
 * @param crackSeed     裂纹形状种子，同输入恒定，保证视觉不闪
 * @param note          结论说明，便于护目镜 / 日志排查
 */
public record DamageResult(
        Outcome outcome,
        float impact,
        int newFracture,
        int fragmentCount,
        float fragmentMaterial,
        long crackSeed,
        String note) {

    /** 命中结论。 */
    public enum Outcome {
        /** 拒绝：保护方块、硬度不足、冷却中。 */
        REJECTED,
        /** 只加裂纹，不掉块。 */
        CRACK,
        /** 脱落：方块整体转为掉落的小数材料，不产生多块碎块。 */
        DISLODGE,
        /** 碎裂：产生 2..5 块碎块。 */
        BREAK
    }

    public boolean changed() {
        return outcome != Outcome.REJECTED;
    }
}
