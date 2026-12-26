package sf.bridge.physics.damage;

/**
 * 破损评估的完整输入：方块自身属性 + 命中现场 + 当前破损等级。
 *
 * @param blockHardness     方块基础硬度（11.8 硬度表，如普通岩石 3.2）
 * @param mass              方块质量（kg，由 MassDelegate 估算，可来自 Sable MassTracker）
 * @param brittleness       脆性 0..1（越高越容易开裂，如砂岩）
 * @param toughness         韧性 0..1（越高越抗破损，如加固岩）
 * @param protectedBlock    是否处于保护状态（出生点 / 结构保护，直接拒绝破坏）
 * @param currentFracture   当前破损等级 0..4
 * @param positionSeed      方块位置的稳定散列，用于同位置同结果
 * @param hit               命中现场数据
 */
public record DamageInput(
        float blockHardness,
        float mass,
        float brittleness,
        float toughness,
        boolean protectedBlock,
        int currentFracture,
        long positionSeed,
        HitContext hit) {

    public DamageInput {
        blockHardness = Math.max(0.0f, finite(blockHardness, 3.2f));
        mass = Math.max(0.0f, finite(mass, 2500.0f));
        brittleness = clamp01(brittleness);
        toughness = clamp01(toughness);
        currentFracture = Math.max(0, Math.min(4, currentFracture));
        if (hit == null) {
            hit = HitContext.bareHand();
        }
    }

    private static float finite(float value, float fallback) {
        return Float.isFinite(value) ? value : fallback;
    }

    private static float clamp01(float value) {
        float v = finite(value, 0.0f);
        return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v);
    }
}
