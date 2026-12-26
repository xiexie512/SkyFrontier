package sf.bridge.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * 代码生成的野外土路（非固定 jigsaw 结构）。
 *
 * 每次放置以原点为中心，随机选一个水平轴向，铺一条短土路：
 *  - 长度 12–20 格，宽度 1–3 格；
 *  - 沿地表高度铺碎石土路，遇水体改铺圆石桥面；
 *  - 只替换草地 / 泥土 / 砂砾 / 沙等松软地表，不凿岩石、木头与已有建筑。
 *
 * 真正跨区块连续路网需要在放置层做路径连通，本轮先落地局部代码生成路段；
 * 后续可在 PlacedFeature / 自定义 biome source 层补连通逻辑。
 */
public class SFRoadFeature extends Feature<NoneFeatureConfiguration> {

    public SFRoadFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        var random = context.random();
        BlockPos origin = context.origin();

        boolean alongX = random.nextBoolean();
        int length = 12 + random.nextInt(9);
        int halfWidth = random.nextInt(2); // 0 => 宽 1，1 => 宽 3
        int half = length / 2;

        boolean placed = false;
        for (int a = -half; a <= half; a++) {
            for (int b = -halfWidth; b <= halfWidth; b++) {
                int x = alongX ? origin.getX() + a : origin.getX() + b;
                int z = alongX ? origin.getZ() + b : origin.getZ() + a;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                BlockPos top = new BlockPos(x, y - 1, z);
                BlockState state = level.getBlockState(top);

                boolean liquid = !level.getFluidState(top).isEmpty();
                BlockPos deck = liquid ? new BlockPos(x, y, z) : top;

                if (liquid) {
                    level.setBlock(deck, Blocks.COBBLESTONE.defaultBlockState(), 2);
                    placed = true;
                    continue;
                }
                if (isReplaceableGround(state)) {
                    level.setBlock(top, Blocks.COARSE_DIRT.defaultBlockState(), 2);
                    placed = true;
                }
            }
        }
        return placed;
    }

    private static boolean isReplaceableGround(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.GRAVEL)
                || state.is(Blocks.SAND)
                || state.is(Blocks.RED_SAND);
    }
}
