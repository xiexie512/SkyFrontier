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
 * 商队驿站（代码生成，非固定 jigsaw 模板）。
 *
 * 以原点为中心铺一块 5×5 野外营地：
 *  - 整平松软地表为 coarse dirt；
 *  - 中央营火，四角原木立柱加羊毛顶，四边木围栏；
 *  - 两侧木桶作为货箱；北侧一排羊毛作为遮阳篷。
 *
 * 只在可替换地表放置；遇水体 / 岩石基底跳过，不在水面或峭壁上硬搭营地。
 */
public class SFCaravanStationFeature extends Feature<NoneFeatureConfiguration> {

    public SFCaravanStationFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();

        boolean grounded = false;
        // 先整平 5×5 地面
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, origin.getX() + dx, origin.getZ() + dz);
                BlockPos top = new BlockPos(origin.getX() + dx, y - 1, origin.getZ() + dz);
                BlockState state = level.getBlockState(top);
                if (!level.getFluidState(top).isEmpty()) {
                    continue;
                }
                if (SFGenGround.isReplaceableGround(state)) {
                    level.setBlock(top, Blocks.COARSE_DIRT.defaultBlockState(), 2);
                    grounded = true;
                }
            }
        }
        if (!grounded) {
            return false;
        }

        int cy = level.getHeight(Heightmap.Types.WORLD_SURFACE, origin.getX(), origin.getZ());

        // 中央营火
        level.setBlock(new BlockPos(origin.getX(), cy, origin.getZ()), Blocks.CAMPFIRE.defaultBlockState(), 2);

        // 四角原木立柱 + 羊毛顶
        int[][] corners = {{-2, -2}, {-2, 2}, {2, -2}, {2, 2}};
        for (int[] c : corners) {
            int cx = origin.getX() + c[0];
            int cz = origin.getZ() + c[1];
            int cyc = level.getHeight(Heightmap.Types.WORLD_SURFACE, cx, cz);
            level.setBlock(new BlockPos(cx, cyc, cz), Blocks.OAK_LOG.defaultBlockState(), 2);
            level.setBlock(new BlockPos(cx, cyc + 1, cz), Blocks.WHITE_WOOL.defaultBlockState(), 2);
        }

        // 四边木围栏（排除角柱）
        for (int i = -1; i <= 1; i++) {
            placeFence(level, origin.getX() + i, origin.getZ() - 2);
            placeFence(level, origin.getX() + i, origin.getZ() + 2);
            placeFence(level, origin.getX() - 2, origin.getZ() + i);
            placeFence(level, origin.getX() + 2, origin.getZ() + i);
        }

        // 两侧木桶货箱
        level.setBlock(new BlockPos(origin.getX() - 1, cy, origin.getZ()), Blocks.BARREL.defaultBlockState(), 2);
        level.setBlock(new BlockPos(origin.getX() + 1, cy, origin.getZ()), Blocks.BARREL.defaultBlockState(), 2);

        // 北侧遮阳篷羊毛
        for (int i = -1; i <= 1; i++) {
            level.setBlock(new BlockPos(origin.getX() + i, cy + 1, origin.getZ() - 2), Blocks.WHITE_WOOL.defaultBlockState(), 2);
        }
        return true;
    }

    private static void placeFence(WorldGenLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        level.setBlock(new BlockPos(x, y, z), Blocks.OAK_FENCE.defaultBlockState(), 2);
    }
}
