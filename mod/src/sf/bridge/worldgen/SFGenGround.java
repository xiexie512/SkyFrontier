package sf.bridge.worldgen;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 世界生成地表判定公共工具：只在松软地表上铺设代码生成结构，
 * 不凿岩石、木头与已有建筑，避免破坏既有地形与遗迹。
 */
public final class SFGenGround {

    private SFGenGround() {
    }

    /** 是否为可被路面 / 结构基础替换的松软地表。 */
    public static boolean isReplaceableGround(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.GRAVEL)
                || state.is(Blocks.SAND)
                || state.is(Blocks.RED_SAND)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.MOSS_BLOCK);
    }
}
