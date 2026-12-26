package sf.bridge.aero;

import com.mojang.serialization.MapCodec;
import dev.eriksonn.aeronautics.content.blocks.propeller.small.BasePropellerBlock;
import dev.eriksonn.aeronautics.content.blocks.propeller.small.BasePropellerBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * 自制桨叶方块：直接继承航空学的 {@link BasePropellerBlock}。
 *
 * <p>继承的好处是轴承对接、反转、扳手旋转、护目镜数据全部沿用上游逻辑，
 * 我们只覆写「用哪个方块实体」与「三档参数」。</p>
 */
public class SfPropellerBlock extends BasePropellerBlock {

    private final PropellerTier tier;

    public SfPropellerBlock(PropellerTier tier, BlockBehaviour.Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public PropellerTier tier() {
        return tier;
    }

    /** 三档共用一个方块实体类型，参数由方块本身决定。 */
    @Override
    public BlockEntityType<? extends BasePropellerBlockEntity> getBlockEntityType() {
        return SFAeroBlocks.PROPELLER_BE;
    }

    /** 反序列化用的缺省工厂（实际注册实例携带真实档位）。 */
    @Override
    public MapCodec<? extends Block> codec() {
        return BlockBehaviour.simpleCodec(props -> new SfPropellerBlock(PropellerTier.LIGHT, props));
    }

    /** 统一的方块属性：木质手感、不挡光。 */
    public static BlockBehaviour.Properties props() {
        return BlockBehaviour.Properties.of()
                .strength(2.0f)
                .sound(SoundType.WOOD)
                .noOcclusion();
    }
}
