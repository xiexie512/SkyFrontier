package sf.bridge.item;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 强化凿子（提示词 11.11「可以加速挖掘的特殊工具」）。
 *
 * <p>比同等级镐更快，且硬度门槛按 1.5 倍计算（见 {@code MiningHandler}），
 * 用来拆加固岩、修正坚硬地形。耐久低于铁镐，逼玩家在「快」与「省」之间取舍。</p>
 */
public class QuarryChiselItem extends DiggerItem {

    /** 相对铁镐的挖掘速度倍率。 */
    public static final float SPEED_MULTIPLIER = 1.8f;
    /** 计算硬度门槛时的等效硬度倍率。 */
    public static final float HARDNESS_MULTIPLIER = 1.5f;

    public QuarryChiselItem(Properties properties) {
        super(Tiers.IRON, BlockTags.MINEABLE_WITH_PICKAXE, properties);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return super.getDestroySpeed(stack, state) * SPEED_MULTIPLIER;
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return super.isCorrectToolForDrops(stack, state);
    }
}
