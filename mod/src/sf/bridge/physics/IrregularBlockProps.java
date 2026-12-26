package sf.bridge.physics;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * 不规则方块的基础属性表（11.8 硬度系统 + 11.7 质量）。
 *
 * <p>这里只放纯数值，不引用方块实例，便于单元自检与后续配置化。
 * 具体方块在注册时通过 {@code BlockBehaviour.Properties.strength(hardness)} 绑定同一套数值，
 * 保证「掉落用的硬度」和「原版挖掘用的硬度」是同一个数。</p>
 */
public final class IrregularBlockProps {

    /** 普通岩石（未加固）基础硬度。 */
    public static final float ROCK_HARDNESS = 3.2f;
    /** 加固岩石基础硬度，明显高于普通岩石。 */
    public static final float REINFORCED_HARDNESS = 6.0f;
    /** 玩家徒手硬度（11.8：玩家也有硬度，仅作基准与推拉判定）。 */
    public static final float PLAYER_HARDNESS = 1.0f;

    /** 普通岩石密度近似（kg/m³），用于质量估算。 */
    public static final float ROCK_DENSITY = 2600.0f;
    /** 加固岩石密度近似。 */
    public static final float REINFORCED_DENSITY = 3100.0f;

    /** 破损等级对有效质量的折减：越破越轻，越容易被推倒。 */
    private static final float[] MASS_FACTOR = {1.00f, 0.96f, 0.90f, 0.82f, 0.70f};

    private IrregularBlockProps() {
    }

    public static float massFactor(int fractureLevel) {
        int index = Math.max(0, Math.min(MASS_FACTOR.length - 1, fractureLevel));
        return MASS_FACTOR[index];
    }

    /** 按硬度推断密度（kg/m³），未知方块回退到普通岩石。 */
    public static float densityFor(float hardness) {
        if (hardness >= REINFORCED_HARDNESS - 0.01f) {
            return REINFORCED_DENSITY;
        }
        return ROCK_DENSITY;
    }

    /**
     * 方块硬度：优先认为自定义岩石走自己的表，其余方块按原版 destroySpeed 折算。
     * 原版破坏时间与 hardness 正相关，这里直接取 destroySpeed × 1.6 作近似。
     */
    public static float hardnessOf(Block block) {
        if (block == Blocks.BEDROCK || block == Blocks.OBSIDIAN) {
            return 50.0f;
        }
        if (block == Blocks.DIRT || block == Blocks.GRASS_BLOCK || block == Blocks.SAND) {
            return 0.6f;
        }
        float speed = block.defaultDestroyTime();
        if (!Float.isFinite(speed) || speed <= 0.0f) {
            return ROCK_HARDNESS;
        }
        return Math.max(0.4f, speed * 1.6f);
    }
}
