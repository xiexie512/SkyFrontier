package sf.bridge.physics.bond;

/**
 * 待黏合的一份小数材料（11.8 材料量 + 11.12 黏合）。
 *
 * <p>{@code amount} 允许大于 1，表示多份同类材料；大于 1 时按数量整体保存，
 * 不把整数部分与小数部分拆成两份——这是用户明确要求的口径。</p>
 *
 * @param materialId 材料 ID（如 minecraft:stone / sfbridge:reinforced_rock）
 * @param amount     材料量，0.15..n
 * @param hardness   该份材料的硬度
 * @param fracture   该份材料的破损等级 0..4（越破越不值钱）
 */
public record BondFragment(String materialId, float amount, float hardness, int fracture) {

    public BondFragment {
        materialId = materialId == null ? "minecraft:stone" : materialId;
        amount = Math.max(0.0f, Float.isFinite(amount) ? amount : 0.0f);
        hardness = Math.max(0.0f, Float.isFinite(hardness) ? hardness : 0.0f);
        fracture = Math.max(0, Math.min(4, fracture));
    }

    public static BondFragment of(String materialId, float amount, float hardness) {
        return new BondFragment(materialId, amount, hardness, 0);
    }
}
