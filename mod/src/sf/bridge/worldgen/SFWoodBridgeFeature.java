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
 * 木桥（代码生成，非固定模板）。
 *
 * 随机选一个水平轴向，铺一条 10–14 格、宽 3 的橡木木板桥：
 *  - 地面段贴地表铺设；跨水段桥面抬到水面上一格，下方铺圆石桥墩；
 *  - 两侧原木护栏；遇岩石 / 硬地凸起不强行架桥。
 */
public class SFWoodBridgeFeature extends Feature<NoneFeatureConfiguration> {

    public SFWoodBridgeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        var random = context.random();
        BlockPos origin = context.origin();

        boolean alongX = random.nextBoolean();
        int length = 10 + random.nextInt(5);
        int half = length / 2;
        boolean placed = false;

        for (int a = -half; a <= half; a++) {
            for (int b = -1; b <= 1; b++) {
                int x = alongX ? origin.getX() + a : origin.getX() + b;
                int z = alongX ? origin.getZ() + b : origin.getZ() + a;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                BlockPos top = new BlockPos(x, y - 1, z);
                BlockState state = level.getBlockState(top);
                boolean liquid = !level.getFluidState(top).isEmpty();

                if (liquid) {
                    // 跨水：圆石桥墩 + 抬高桥面
                    level.setBlock(top, Blocks.COBBLESTONE.defaultBlockState(), 2);
                    level.setBlock(new BlockPos(x, y, z), Blocks.OAK_PLANKS.defaultBlockState(), 2);
                    placed = true;
                } else if (SFGenGround.isReplaceableGround(state)) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.OAK_PLANKS.defaultBlockState(), 2);
                    placed = true;
                }
                // 两侧护栏（只在桥面边缘格）
                if (b == -1 || b == 1) {
                    BlockPos rail = new BlockPos(x, y + 1, z);
                    if (level.getBlockState(rail).isAir()) {
                        level.setBlock(rail, Blocks.OAK_LOG.defaultBlockState(), 2);
                    }
                }
            }
        }
        return placed;
    }
}
