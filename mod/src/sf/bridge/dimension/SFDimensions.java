package sf.bridge.dimension;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import sf.bridge.SFBridge;

/**
 * 18.1 / 18.4 新维度「门后世界」。
 *
 * <p>维度 id {@code sf:skyfrontier}，高度 2048 ~ -512（由数据包
 * {@code data/sf/dimension_type/skyfrontier.json} 定义）。</p>
 *
 * <p>十座门按 {@code boss} 序号 0..9 各自落到一个群系上：先在新区里做一次粗网格
 * 采样（只生成到 BIOMES 阶段，代价很低），找到目标群系的坐标；找不到就退回固定坐标，
 * 保证传送一定成功。</p>
 */
public final class SFDimensions {

    public static final ResourceKey<Level> FRONTIER = ResourceKey.create(
            net.minecraft.core.registries.Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, "skyfrontier"));

    /** 十座门依次对应的群系（顺序 = boss 序号）。 */
    public static final String[] PORTAL_BIOMES = {
            "sf:frontier_meadow", "sf:frontier_pine", "sf:frontier_blossom", "sf:frontier_canyon",
            "sf:frontier_glacier", "sf:frontier_swamp", "sf:frontier_highland", "sf:frontier_dune",
            "sf:frontier_abyss", "sf:frontier_crystal",
    };

    public static final String[] PORTAL_NAMES = {
            "风息草甸", "铁松林", "落英林", "赤砂峡谷", "静雪原",
            "低语沼泽", "苍脊高原", "流沙丘陵", "深霾林", "晶簇台地",
    };

    /** 每个群系的兜底落点（采样失败时用），间距 1500 格避免重复。 */
    private static final int FALLBACK_STEP = 1500;

    private SFDimensions() {
    }

    public static ServerLevel frontier(ServerPlayer player) {
        return player.server.getLevel(FRONTIER);
    }

    /** 门后世界是否已加载（数据包维度没被识别时为 null）。 */
    public static boolean available(ServerPlayer player) {
        return frontier(player) != null;
    }

    /**
     * 找目标群系的落点：粗网格采样，只走到 BIOMES 阶段。
     * 采样范围 4096 格、步长 512，最多 64 次；命中即返回，未命中退回固定坐标。
     */
    public static BlockPos landing(ServerLevel level, int index) {
        String target = PORTAL_BIOMES[Math.floorMod(index, PORTAL_BIOMES.length)];
        int step = 512;
        int reach = 4096;
        for (int ring = 0; ring <= reach / step; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) {
                        continue;
                    }
                    int x = dx * step;
                    int z = dz * step;
                    if (biomeId(level, x, z).equals(target)) {
                        return new BlockPos(x, 0, z);
                    }
                }
            }
        }
        int fx = (index + 1) * FALLBACK_STEP;
        return new BlockPos(fx, 0, 0);
    }

    private static String biomeId(ServerLevel level, int x, int z) {
        Holder<Biome> biome = level.getBiome(new BlockPos(x, 200, z));
        return biome.unwrapKey().map(k -> k.location().toString()).orElse("minecraft:plains");
    }

    /** 取落点地表高度（会把该区块生成到 FULL）。 */
    public static BlockPos surface(ServerLevel level, BlockPos horizontal) {
        level.getChunk(horizontal.getX() >> 4, horizontal.getZ() >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, horizontal.getX(), horizontal.getZ());
        if (y <= level.getMinBuildHeight() + 4) {
            y = level.getSeaLevel();
        }
        return new BlockPos(horizontal.getX(), y + 1, horizontal.getZ());
    }

    /** 落点脚下垫一层石头，避免正好落在水面上或半空。 */
    public static void ensureFooting(ServerLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        if (level.getBlockState(below).isAir() || !level.getFluidState(below).isEmpty()) {
            level.setBlockAndUpdate(below, Blocks.STONE.defaultBlockState());
        }
    }
}
