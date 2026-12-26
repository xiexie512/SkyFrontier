package sf.bridge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import sf.bridge.dimension.PortalTravel;

/**
 * 18.4 门：十座门共用一种方块，用 {@code boss} 0..9 区分通往哪个群系。
 *
 * <p>没有碰撞体积、会自发光，右键触发传送：
 * 主世界一侧进新区，门后世界一侧回主世界。</p>
 */
public class FrontierPortalBlock extends Block {

    public static final IntegerProperty BOSS = IntegerProperty.create("boss", 0, 9);

    public FrontierPortalBlock() {
        super(Block.Properties.of()
                .strength(-1.0f, 3600000.0f)
                .noCollission()
                .lightLevel(state -> 11)
                .sound(SoundType.GLASS));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BOSS);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.box(0.0, 0.0, 0.375, 1.0, 1.0, 0.625);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        if (level.dimension().equals(sf.bridge.dimension.SFDimensions.FRONTIER)) {
            PortalTravel.leave(serverPlayer);
        } else {
            PortalTravel.enter(serverPlayer, state.getValue(BOSS));
        }
        return InteractionResult.CONSUME;
    }
}
