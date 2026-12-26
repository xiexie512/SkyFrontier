package sf.bridge.irregular;

import dev.ryanhcode.sable.api.block.BlockSubLevelCollisionShape;
import dev.ryanhcode.sable.api.block.BlockSubLevelCustomCenterOfMass;
import dev.ryanhcode.sable.api.block.BlockSubLevelDynamicCollider;
import dev.ryanhcode.sable.api.physics.collider.VoxelColliderData;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/**
 * 装了 Sable 时才用的普通不规则岩石：把三个子层级接口挂上。
 *
 * <p>这个类里出现的 {@code dev.ryanhcode.sable.*} 类型只在本类被实例化时才加载，
 * 所以 {@code SFBlocks} 必须用 {@code ModList.get().isLoaded("sable")} 守住这里。
 * 基类 {@link IrregularBlockBase} 不 implements 任何 Sable 接口，没装 Sable 的实例照样能注册、能玩。</p>
 */
public class SableIrregularRockBlock extends IrregularRockBlock
        implements BlockSubLevelCollisionShape, BlockSubLevelCustomCenterOfMass, BlockSubLevelDynamicCollider {

    public SableIrregularRockBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getSubLevelCollisionShape(BlockGetter level, BlockState state) {
        // 子层级烘焙时拿不到具体坐标，用状态等级 + 固定种子，保证同等级形状一致。
        return IrregularShape.shape(state.getValue(FRACTURE), 0x5DEECE66DL);
    }

    @Override
    public Vector3dc getCenterOfMass(BlockGetter level, BlockState state) {
        int fracture = state.getValue(FRACTURE);
        double sink = fracture * 0.03;
        return new Vector3d(0.5, Math.max(0.2, 0.5 - sink), 0.5);
    }

    @Override
    public void buildBoxes(VoxelColliderData data) {
        data.clearBoxes();
        // 装配后按整格提供碰撞，细节外形由子层级的自适应碰撞体再做细分。
        data.addBox(new Vector3d(0.0, 0.0, 0.0), new Vector3d(1.0, 1.0, 1.0));
    }
}
