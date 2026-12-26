package sf.bridge.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import sf.bridge.block.SFBlocks;

/**
 * 11.9 地形自然不规则方块生成（代码侧）。
 *
 * <p>只在区块首次生成时跑（作为 {@code top_layer_modification} 阶段的 Feature），
 * 不做 ChunkEvent.Load 二次补块，已生成区块结果固化、同种子同结果。</p>
 *
 * <p>口径：</p>
 * <ul>
 *   <li>只替换「裸露的天然岩石」最表层 1–2 格，下方保持连续，避免悬空；</li>
 *   <li>坡度陡（山体/岩壁）密度高，缓坡密度低，中间过渡带跳过，避免人工整齐边界；</li>
 *   <li>表面起伏噪声调制密度，让同一坡面也有疏密变化；</li>
 *   <li>带 BlockEntity 的方块（祭坛、传送门等功能方块）一律跳过，保护剧情/Boss 场地；</li>
 *   <li>单区块上限 {@code max-per-chunk}（默认 48）。</li>
 * </ul>
 */
public class SFTerrainIrregularFeature extends Feature<NoneFeatureConfiguration> {

    public SFTerrainIrregularFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        TerrainIrregularConfig cfg = TerrainIrregularConfig.get();
        if (!cfg.enabled()) {
            return false;
        }
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        int baseX = origin.getX() & ~15;
        int baseZ = origin.getZ() & ~15;
        long seed = chunkSeed(level.getSeed(), baseX >> 4, baseZ >> 4, cfg.fixedSeed());

        int placed = 0;
        for (int dx = 0; dx < 16 && placed < cfg.maxPerChunk(); dx++) {
            for (int dz = 0; dz < 16 && placed < cfg.maxPerChunk(); dz++) {
                int wx = baseX + dx;
                int wz = baseZ + dz;
                int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, wz) - 1;
                BlockPos top = new BlockPos(wx, surfaceY, wz);
                BlockState state = level.getBlockState(top);

                if (!isNativeRock(state)) {
                    continue;
                }
                // 功能方块（祭坛/传送门/箱子）不参与地形替换
                if (!cfg.allowInProtected() && state.hasBlockEntity()) {
                    continue;
                }

                int slope = slopeOf(level, wx, wz, surfaceY, (int) Math.max(1, Math.round(cfg.slopeRadius())));
                double slopeNorm = Mth.clamp(slope / cfg.slopeFullScale(), 0.0, 1.0);
                boolean mountain = slopeNorm >= cfg.mountainThreshold();
                boolean plain = slopeNorm <= cfg.plainThreshold() - cfg.mountainThreshold();
                if (!mountain && !plain) {
                    continue;
                }
                double density = mountain ? cfg.mountainDensity() : cfg.plainDensity();
                double noise = valueNoise(seed, wx, wz, cfg.surfaceNoiseScale());
                // 0.55..1.45 的密度调制：同一坡面也疏密不均
                double gain = 0.55 + 0.9 * noise;
                if (hash01(seed, wx, surfaceY, wz) >= density * gain) {
                    continue;
                }

                BlockState irregular = SFBlocks.IRREGULAR_ROCK_BLOCK.defaultBlockState();
                if (!level.setBlock(top, irregular, 2)) {
                    continue;
                }
                placed++;

                // 山体再往下啃一层，形成厚度感（仍只动天然岩石）
                if (mountain && hash01(seed ^ 0x9E3779B9L, wx, surfaceY - 1, wz) < cfg.mountainDensity() * 0.5) {
                    BlockPos below = top.below();
                    if (isNativeRock(level.getBlockState(below))) {
                        level.setBlock(below, irregular, 2);
                    }
                }
            }
        }
        return placed > 0;
    }

    private static long chunkSeed(long worldSeed, int chunkX, int chunkZ, boolean fixed) {
        if (!fixed) {
            return System.nanoTime();
        }
        long h = worldSeed;
        h ^= (long) chunkX * 0x9E3779B97F4A7C15L;
        h ^= (long) chunkZ * 0xC2B2AE3D27D4EB4FL;
        return mix(h);
    }

    private static int slopeOf(WorldGenLevel level, int x, int z, int centerY, int radius) {
        int min = centerY;
        int max = centerY;
        int h = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x + radius, z);
        min = Math.min(min, h);
        max = Math.max(max, h);
        h = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x - radius, z);
        min = Math.min(min, h);
        max = Math.max(max, h);
        h = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z + radius);
        min = Math.min(min, h);
        max = Math.max(max, h);
        h = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z - radius);
        min = Math.min(min, h);
        max = Math.max(max, h);
        return max - min;
    }

    private static boolean isNativeRock(BlockState state) {
        Block b = state.getBlock();
        return b == Blocks.STONE
                || b == Blocks.DEEPSLATE
                || b == Blocks.TUFF
                || b == Blocks.ANDESITE
                || b == Blocks.DIORITE
                || b == Blocks.GRANITE
                || b == Blocks.CALCITE
                || b == Blocks.DRIPSTONE_BLOCK
                || b == Blocks.BLACKSTONE
                || b == Blocks.BASALT;
    }

    // —— 确定性噪声：同种子同坐标永远同一结果 ——

    private static double valueNoise(long seed, int x, int z, double scale) {
        double fx = x * scale;
        double fz = z * scale;
        int x0 = Mth.floor(fx);
        int z0 = Mth.floor(fz);
        double tx = fx - x0;
        double tz = fz - z0;
        double n00 = hash01(seed, x0, 0, z0);
        double n10 = hash01(seed, x0 + 1, 0, z0);
        double n01 = hash01(seed, x0, 0, z0 + 1);
        double n11 = hash01(seed, x0 + 1, 0, z0 + 1);
        double a = Mth.lerp(tx, n00, n10);
        double b = Mth.lerp(tx, n01, n11);
        return Mth.lerp(tz, a, b);
    }

    private static double hash01(long seed, int x, int y, int z) {
        long h = seed;
        h ^= (long) x * 0x8DA6B343L;
        h ^= (long) y * 0xD8163841L;
        h ^= (long) z * 0xCB1AB31FL;
        return (double) (mix(h) >>> 11) / (double) (1L << 53);
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xff51afd7ed558ccdL;
        z = (z ^ (z >>> 33)) * 0xc4ceb9fe1a85ec53L;
        return z ^ (z >>> 33);
    }
}
