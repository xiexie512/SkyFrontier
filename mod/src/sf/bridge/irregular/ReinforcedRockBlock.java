package sf.bridge.irregular;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * 加固不规则岩石（硬度 6.0）。
 *
 * <p>用于遗迹深处与 Boss 竞技场外壁：同样的不规则外形，但普通工具很难修正，
 * 想拆开需要更高硬度的手持物，或者先用特殊工具把硬度打下去。</p>
 */
public class ReinforcedRockBlock extends IrregularBlockBase {

    public static final MapCodec<ReinforcedRockBlock> CODEC = BlockBehaviour.simpleCodec(ReinforcedRockBlock::new);

    public ReinforcedRockBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    public static BlockBehaviour.Properties props() {
        return BlockBehaviour.Properties.of()
                .strength(6.0f, 12.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.DEEPSLATE);
    }

    @Override
    public MapCodec<? extends net.minecraft.world.level.block.Block> codec() {
        return CODEC;
    }
}
