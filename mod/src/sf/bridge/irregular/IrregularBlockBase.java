package sf.bridge.irregular;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 不规则方块基类：把「破损等级 → 外形 / 碰撞 / 质量 / 子层级物理」串起来。
 *
 * <p><b>为什么这里不再实现 Sable 接口</b>：{@code dev.ryanhcode.sable.*} 只在装了 Sable 的实例里存在，
 * 一旦本类在类签名上 implements 它，没装 Sable 的实例在注册方块时就会抛
 * {@code NoClassDefFoundError}，把整个注册表阶段打崩（实测会连锁到
 * 「Failed to wait for future Registry initialization」+ 玩家渲染器层丢失导致客户端崩溃）。
 * 所以 Sable 三接口移到 {@link SableIrregularRockBlock} / {@link SableReinforcedRockBlock} 两个子类，
 * 由 {@code SFBlocks} 在 {@code ModList.get().isLoaded("sable")} 为真时才实例化。</p>
 *
 * <p>破损等级用方块状态（0..4）而不是独立 BlockEntity 字段，
 * 这样破坏进度能随区块保存、随状态同步，也不会因为 BE 丢失退回完整方块。</p>
 */
public abstract class IrregularBlockBase extends Block implements EntityBlock {

    /** 破损等级属性，0 = 完整，4 = 濒临脱落。 */
    public static final IntegerProperty FRACTURE = IntegerProperty.create("fracture", 0, 4);

    protected IrregularBlockBase(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FRACTURE, 0));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IrregularBlockEntity(pos, state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FRACTURE);
    }

    // —— 原版形状：按位置散列生成，同位置恒定 ——

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return IrregularShape.shape(state.getValue(FRACTURE), IrregularShape.seedOf(pos.asLong()));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return IrregularShape.shape(state.getValue(FRACTURE), IrregularShape.seedOf(pos.asLong()));
    }

    /** 破损越深遮光越少，避免破损方块还投一整块阴影。 */
    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(FRACTURE) >= 2;
    }

}
