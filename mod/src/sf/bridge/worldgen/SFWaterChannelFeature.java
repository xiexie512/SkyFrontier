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
 * 水渠（代码生成，非固定模板）。
 *
 * 随机选一个水平轴向，挖一条 12–16 格、宽 3 的石砌水渠：
 *  - 中间一格铺圆石渠底并蓄静态水；
 *  - 两侧石砖渠壁，并在侧壁上方再叠一格挡水沿，把水夹在渠槽内不外漫；
 *  - 只在松软地表 / 水体上开挖，遇岩石硬地跳过。
 */
public class SFWaterChannelFeature extends Feature<NoneFeatureConfiguration> {

    public SFWaterChannelFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        var random = context.random();
        BlockPos origin = context.origin();

        boolean alongX = random.nextBoolean();
        int length = 12 + random.nextInt(5);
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

                if (!liquid && !SFGenGround.isReplaceableGround(state)) {
                    continue;
                }

                if (b == 0) {
                    // 渠底 + 蓄水中沟
                    level.setBlock(top, Blocks.COBBLESTONE.defaultBlockState(), 2);
                    level.setBlock(new BlockPos(x, y, z), Blocks.WATER.defaultBlockState(), 2);
                    placed = true;
                } else {
                    // 两侧石砖渠壁：地表层铺石砖，上方再叠一格挡水沿，把水夹在渠槽内
                    level.setBlock(new BlockPos(x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
                    level.setBlock(new BlockPos(x, y + 1, z), Blocks.STONE_BRICKS.defaultBlockState(), 2);
                    placed = true;
                }
            }
        }
        return placed;
    }
}
