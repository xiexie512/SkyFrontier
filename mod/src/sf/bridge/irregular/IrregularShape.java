package sf.bridge.irregular;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 不规则方块外形生成（11.7 L0 静态方块 / 11.9 地形起伏）。
 *
 * <p>用 2×2×2 的八格拆分来近似「表面起伏」：每格独立内缩一点，
 * 破损等级越高，被削掉的格子越多。所有随机都来自 {@code seed}，
 * 因此同一个方块每次刷新都是同一个形状——不会因为重进世界而变形。</p>
 *
 * <p>输出同时供两条链路使用：原版碰撞箱（{@link #shape}）与
 * Sable 子层级碰撞数据（{@link #boxes}），两者共用同一份格表，
 * 避免「看着有缺口、实际能站上去」的穿帮。</p>
 */
public final class IrregularShape {

    /** 每轴拆分格数。 */
    private static final int DIV = 2;
    /** 单格最大内缩比例。 */
    private static final double MAX_INSET = 0.12;

    private IrregularShape() {
    }

    /**
     * 生成该方块的外形格表。
     *
     * @param fracture 破损等级 0..4
     * @param seed     方块位置散列
     */
    public static List<AABB> boxes(int fracture, long seed) {
        List<AABB> result = new ArrayList<>(8);
        if (fracture <= 0) {
            result.add(new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0));
            return result;
        }

        Random random = new Random(seed ^ (fracture * 0x9E3779B97F4A7C15L));
        int dropCount = switch (Math.min(4, fracture)) {
            case 1 -> 0;
            case 2 -> 1;
            case 3 -> 2;
            default -> 3;
        };

        // 先固定顺序列出 8 格，再按随机挑出要削掉的格子（始终保留至少 5 格）。
        List<int[]> cells = new ArrayList<>(8);
        for (int x = 0; x < DIV; x++) {
            for (int y = 0; y < DIV; y++) {
                for (int z = 0; z < DIV; z++) {
                    cells.add(new int[]{x, y, z});
                }
            }
        }
        boolean[] dropped = new boolean[8];
        for (int i = 0; i < dropCount && i < 3; i++) {
            int index;
            do {
                index = random.nextInt(8);
            } while (dropped[index]);
            dropped[index] = true;
        }

        double cellSize = 1.0 / DIV;
        for (int i = 0; i < cells.size(); i++) {
            if (dropped[i]) {
                continue;
            }
            int[] cell = cells.get(i);
            double minX = cell[0] * cellSize + inset(random);
            double minY = cell[1] * cellSize + inset(random);
            double minZ = cell[2] * cellSize + inset(random);
            double maxX = (cell[0] + 1) * cellSize - inset(random);
            double maxY = (cell[1] + 1) * cellSize - inset(random);
            double maxZ = (cell[2] + 1) * cellSize - inset(random);
            result.add(new AABB(minX, minY, minZ, Math.max(minX + 0.05, maxX),
                    Math.max(minY + 0.05, maxY), Math.max(minZ + 0.05, maxZ)));
        }
        if (result.isEmpty()) {
            result.add(new AABB(0.1, 0.1, 0.1, 0.9, 0.9, 0.9));
        }
        return result;
    }

    /** 合并成原版碰撞箱。 */
    public static VoxelShape shape(int fracture, long seed) {
        VoxelShape base = Shapes.empty();
        for (AABB box : boxes(fracture, seed)) {
            base = Shapes.or(base, Shapes.create(box));
        }
        return base;
    }

    /** 方块位置 → 稳定种子。 */
    public static long seedOf(long blockPosLong) {
        long h = blockPosLong * 0x9E3779B97F4A7C15L;
        h ^= (h >>> 31);
        h *= 0xBF58476D1CE4E5B9L;
        return h ^ (h >>> 29);
    }

    private static double inset(Random random) {
        return random.nextDouble() * MAX_INSET;
    }
}
