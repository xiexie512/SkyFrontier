package sf.bridge.irregular;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import sf.bridge.block.SFBlockEntities;

/**
 * 不规则方块的方块实体：只保存「这块方块自己的」数据。
 *
 * <p>破损等级放在方块状态里（随 chunk 与状态同步），这里保存的是
 * 位置散列种子与剩余材料量——两者都影响碎块掉落的形状与数量，
 * 丢了就会让同一块方块前后表现不一致，所以要落盘。</p>
 */
public class IrregularBlockEntity extends BlockEntity {

    private long shapeSeed;
    private float material = 1.0f;

    public IrregularBlockEntity(BlockPos pos, BlockState state) {
        super(SFBlockEntities.IRREGULAR, pos, state);
        this.shapeSeed = IrregularShape.seedOf(pos.asLong());
    }

    public long shapeSeed() {
        return shapeSeed;
    }

    public float material() {
        return material;
    }

    public void setMaterial(float material) {
        this.material = Math.max(0.0f, material);
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("ShapeSeed", shapeSeed);
        tag.putFloat("Material", material);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("ShapeSeed")) {
            shapeSeed = tag.getLong("ShapeSeed");
        }
        if (tag.contains("Material")) {
            material = tag.getFloat("Material");
        }
    }

    /** 首次同步给客户端时带上这两个字段，避免客户端算出另一种外形。 */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }
}
