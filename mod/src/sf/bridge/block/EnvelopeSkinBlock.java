package sf.bridge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * 11.6 蒙皮方块的<b>自包含替代实现</b>（不依赖未安装的 Aeronautics）。
 *
 * <p>原设定是给飞艇气囊贴 16 色蒙皮；这里用同一种方块 + {@link DyeColor} 属性表达 16 色，
 * 好处是：</p>
 * <ul>
 *   <li>只有一个注册表键，16 色靠 blockstate variant 区分，装配/存档开销最小；</li>
 *   <li>手持任意染料右键即可就地改色，不用破坏重贴，符合「蒙皮」的手感；</li>
 *   <li>不引用任何航空学类，未装 Aeronautics 时也能正常注册与放置。</li>
 * </ul>
 *
 * <p>蒙皮本身很轻（0.2 硬度、羊毛音效、不透光但薄），用来包外壳与做装饰面，
 * 不承担结构承重——承重交给不规则方块与 L3 结构组。</p>
 */
public class EnvelopeSkinBlock extends Block {

    /** 蒙皮颜色（16 色），属性名固定为 color。 */
    public static final EnumProperty<DyeColor> COLOR = EnumProperty.create("color", DyeColor.class);

    public EnvelopeSkinBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(COLOR, DyeColor.WHITE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COLOR);
    }

    /** 手持染料右键：就地把这一块蒙皮改成染料颜色（创造模式不消耗染料）。 */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                        Player player, InteractionHand hand,
                                        net.minecraft.world.phys.BlockHitResult hit) {
        if (!(stack.getItem() instanceof DyeItem dye)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        DyeColor target = dye.getDyeColor();
        if (state.getValue(COLOR) == target) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(COLOR, target), Block.UPDATE_ALL);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return ItemInteractionResult.SUCCESS;
    }

    /** 蒙皮默认色对应的方块状态，供放置与调试命令使用。 */
    public static BlockState withColor(BlockState base, DyeColor color) {
        return base.setValue(COLOR, color);
    }

    /** 供 {@link UseOnContext} 之外的地方判断手持物是不是染料。 */
    public static boolean isDye(ItemStack stack) {
        return stack.getItem() instanceof DyeItem;
    }
}
