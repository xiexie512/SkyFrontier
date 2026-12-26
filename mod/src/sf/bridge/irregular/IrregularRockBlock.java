package sf.bridge.irregular;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * 普通不规则岩石（硬度 3.2）。
 *
 * <p>主世界与新维度里「山体更高、深处更深」的地形起伏，就是用它替代一部分原版石方块：
 * 外形带凹陷、可逐点挖掘、可被打碎成小数材料。</p>
 */
public class IrregularRockBlock extends IrregularBlockBase {

    public static final MapCodec<IrregularRockBlock> CODEC = BlockBehaviour.simpleCodec(IrregularRockBlock::new);

    public IrregularRockBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** 注册时统一的属性：硬度 3.2、需正确工具、石质音效。 */
    public static BlockBehaviour.Properties props() {
        return BlockBehaviour.Properties.of()
                .strength(3.2f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE);
    }

    @Override
    public MapCodec<? extends net.minecraft.world.level.block.Block> codec() {
        return CODEC;
    }
}
