package sf.bridge.quest;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import sf.bridge.block.SFBlocks;

/**
 * 射箭比赛命中计数（支线 side.047）。
 *
 * JustQuests 原生目标类型不含「箭矢命中自定义方块」，这里通过投射物撞击事件，
 * 判断命中的方块是否为射箭靶，取发射玩家累加命中计数：
 *  - 玩家持久化 NBT：archery:hit（供桥接 / 后续扩展读取）；
 *  - dummy 记分板 sf_archery_hits（供命令 / 任务记分板目标读取）。
 * 事件不取消：箭矢照常扎在靶上或掉落，不改变原版投射物行为。
 */
public final class ArcheryEvents {

    /** 射箭命中记分板 objective 名（dummy，由 init_objectives 函数创建）。 */
    public static final String ARCHERY_OBJECTIVE = "sf_archery_hits";

    private ArcheryEvents() {
    }

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (projectile == null || projectile.level().isClientSide) {
            return;
        }
        if (!(projectile.getOwner() instanceof Player player)) {
            return;
        }
        HitResult ray = event.getRayTraceResult();
        if (ray == null || ray.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos pos = ((BlockHitResult) ray).getBlockPos();
        BlockState state = projectile.level().getBlockState(pos);
        if (SFBlocks.TARGET_BLOCK == null || !state.is(SFBlocks.TARGET_BLOCK)) {
            return;
        }
        SfQuestCounter.increment(player, "archery:hit", 1);

        // 同步累加 dummy 记分板；objective 尚未创建时跳过，不报错。
        Scoreboard board = player.getScoreboard();
        Objective objective = board.getObjective(ARCHERY_OBJECTIVE);
        if (objective != null) {
            board.getOrCreatePlayerScore(player, objective).add(1);
        }
    }
}
