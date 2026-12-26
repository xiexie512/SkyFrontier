package sf.bridge.physics.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import sf.bridge.SFBridge;
import sf.bridge.irregular.IrregularBlockBase;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 11.7 L3 结构组：挖掉一块之后，悬空的一整组同类方块一起塌。
 *
 * <p>只在破坏不规则方块后触发，判定很克制：</p>
 * <ol>
 *   <li>从被破坏位置沿同 id 方块广度优先，最多看 MAX_GROUP 块；</li>
 *   <li>组里任何一块脚下是别的实心方块，就算站住了，不塌；</li>
 *   <li>整组都没支撑 → 判定为悬空结构组：逐块转成 {@link FallingBlockEntity}（L2 碎块实体化），
 *       按原方块外观下落，落地转掉落物。</li>
 * </ol>
 *
 * <p>为什么不接刚体：L4/L5 的整体刚体由航空学那条线承担；方块世界只需要
 * 「看着塌下来」这一层，用原版落沙实体最稳，也不会把服务端拖垮。</p>
 */
@EventBusSubscriber(modid = SFBridge.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class StructureCollapse {

    /** 单次塌落的最大方块数，超过不再扩散（护住帧率）。 */
    public static final int MAX_GROUP = 48;
    /** 组太小时不值得当成结构，避免挖一块就塌一块。 */
    public static final int MIN_GROUP = 8;
    /** 塌落时每块的水平散开，避免整组叠成一根柱子。 */
    private static final double SCATTER = 0.18D;

    private StructureCollapse() {
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockPos origin = event.getPos();
        BlockState originState = level.getBlockState(origin);
        if (!isIrregular(originState)) {
            return;
        }
        List<BlockPos> group = collectGroup(level, origin, originState);
        if (!bigEnough(group)) {
            return;
        }
        if (hasSupport(level, group)) {
            return;
        }
        collapse(level, group);
    }

    /** 组大小是否达到结构组的门槛。 */
    private static boolean bigEnough(List<BlockPos> group) {
        int need = MIN_GROUP;
        return group.size() >= need;
    }

    /** 从 origin 出发收集同 id 的连通组。 */
    private static List<BlockPos> collectGroup(ServerLevel level, BlockPos origin, BlockState state) {
        List<BlockPos> group = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(origin);
        seen.add(origin);
        int cap = MAX_GROUP;
        int guard = cap * 8;
        while (!queue.isEmpty() && guard-- > 0) {
            if (group.size() >= cap) {
                break;
            }
            BlockPos pos = queue.poll();
            group.add(pos);
            for (Direction dir : Direction.values()) {
                BlockPos next = pos.relative(dir);
                if (seen.contains(next) || !level.isLoaded(next)) {
                    continue;
                }
                if (level.getBlockState(next).getBlock() == state.getBlock()) {
                    seen.add(next);
                    queue.add(next);
                }
            }
        }
        return group;
    }

    /** 组里只要有一块脚下是别的实心方块，就还算站着。 */
    private static boolean hasSupport(ServerLevel level, List<BlockPos> group) {
        for (BlockPos pos : group) {
            BlockPos below = pos.below();
            if (group.contains(below)) {
                continue;
            }
            BlockState under = level.getBlockState(below);
            if (!under.isAir() && under.isSolidRender(level, below)) {
                return true;
            }
        }
        return false;
    }

    /** 整组转成落沙实体，带一点水平散开。 */
    private static void collapse(ServerLevel level, List<BlockPos> group) {
        for (BlockPos pos : group) {
            BlockState state = level.getBlockState(pos);
            if (!isIrregular(state)) {
                continue;
            }
            level.removeBlock(pos, false);
            FallingBlockEntity falling = FallingBlockEntity.fall(level, pos, state);
            falling.dropItem = true;
            falling.setDeltaMovement(new Vec3(
                    (level.random.nextDouble() - 0.5D) * SCATTER,
                    -0.02D,
                    (level.random.nextDouble() - 0.5D) * SCATTER));
            falling.setStartPos(pos);
        }
        BlockPos first = group.get(0);
        level.playSound(null, first.getX(), first.getY(), first.getZ(),
                SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, 1.0F, 0.7F);
    }

    private static boolean isIrregular(BlockState state) {
        return state.getBlock() instanceof IrregularBlockBase;
    }
}
