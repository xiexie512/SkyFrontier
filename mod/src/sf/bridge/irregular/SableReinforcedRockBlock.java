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

/** 装了 Sable 时才用的加固不规则岩石，接口行为与 {@link SableIrregularRockBlock} 一致。 */
public class SableReinforcedRockBlock extends ReinforcedRockBlock
        implements BlockSubLevelCollisionShape, BlockSubLevelCustomCenterOfMass, BlockSubLevelDynamicCollider {

    public SableReinforcedRockBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getSubLevelCollisionShape(BlockGetter level, BlockState state) {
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
        data.addBox(new Vector3d(0.0, 0.0, 0.0), new Vector3d(1.0, 1.0, 1.0));
    }
}
