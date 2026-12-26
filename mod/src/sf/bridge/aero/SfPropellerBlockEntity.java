package sf.bridge.aero;

import dev.eriksonn.aeronautics.content.blocks.propeller.small.BasePropellerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 自制桨叶的方块实体：把三档参数喂给航空学的气动求解。
 *
 * <p>上游 {@code BasePropellerBlockEntity} 负责转速读取、子层级推力施加、
 * 护目镜数值输出；这里只回答「推力多大、气流多大、半径多少」。</p>
 */
public class SfPropellerBlockEntity extends BasePropellerBlockEntity {

    public SfPropellerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** 档位取自方块本身，同一个实体类型即可服务三档。 */
    public PropellerTier tier() {
        BlockState state = getBlockState();
        if (state.getBlock() instanceof SfPropellerBlock propeller) {
            return propeller.tier();
        }
        return PropellerTier.LIGHT;
    }

    @Override
    public double getConfigThrust() {
        return tier().thrust();
    }

    @Override
    public double getConfigAirflow() {
        return tier().airflow();
    }

    @Override
    public float getRadius() {
        return tier().radius();
    }

    @Override
    public float getOffset() {
        return tier().offset();
    }
}
