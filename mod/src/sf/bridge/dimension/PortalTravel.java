package sf.bridge.dimension;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import sf.bridge.block.SFBlocks;
import sf.bridge.ruin.RuinCoreEvents;
import sf.bridge.ruin.SFBossKeys;
import sf.bridge.ruin.SFProgress;

/**
 * 18.4 十座门的传送落地。
 *
 * <p>主世界 → 门后世界：门按 {@code boss} 序号落到对应群系，落点脚下垫石头，
 * 并在落点旁放一块回程门（同一方块、同一序号），右键即可回来。</p>
 * <p>门后世界 → 主世界：回到主世界出生点，并尽可能落到地表。</p>
 *
 * <p>门槛：门只在对应 Boss 被打赢过之后才响应；没解锁时只给一句提示，把人留在原地。</p>
 */
public final class PortalTravel {

    private PortalTravel() {
    }

    /** 门的解锁位与遗迹进度共用一套 id：portal_&lt;bossId&gt;。 */
    public static String portalId(int index) {
        String bossId = SFBossKeys.DEFS.get(Math.floorMod(index, SFBossKeys.DEFS.size())).bossId();
        return RuinCoreEvents.portalId(bossId);
    }

    public static boolean unlocked(ServerPlayer player, int index) {
        SFProgress progress = RuinCoreEvents.progress(player.server.overworld());
        return progress.portalUnlocked(portalId(index));
    }

    /** 主世界一侧的入口。 */
    public static void enter(ServerPlayer player, int index) {
        ServerLevel target = SFDimensions.frontier(player);
        if (target == null) {
            player.displayClientMessage(Component.literal("门后有东西，但这一侧还没有成形。"), true);
            return;
        }
        if (!unlocked(player, index)) {
            player.displayClientMessage(Component.literal("门是暗的。里面那位还没有被放倒。"), true);
            return;
        }
        BlockPos landing = SFDimensions.surface(target, SFDimensions.landing(target, index));
        SFDimensions.ensureFooting(target, landing);
        // 回程门放在落点东侧两格，先清出空间
        BlockPos returnPos = landing.offset(2, 0, 0);
        clearAround(target, returnPos);
        target.setBlockAndUpdate(returnPos, SFBlocks.frontierPortal(index));

        player.teleportTo(target, landing.getX() + 0.5, landing.getY(), landing.getZ() + 0.5,
                player.getYRot(), player.getXRot());
        target.sendParticles(ParticleTypes.PORTAL, landing.getX() + 0.5, landing.getY() + 1.0,
                landing.getZ() + 0.5, 40, 0.4, 0.8, 0.4, 0.2);
        target.playSound(null, landing, SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.6f, 1.2f);
        player.displayClientMessage(Component.literal("门后：" + SFDimensions.PORTAL_NAMES[index]), true);
    }

    /** 门后世界一侧的回程。 */
    public static void leave(ServerPlayer player) {
        ServerLevel overworld = player.server.overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        BlockPos pos = new BlockPos(spawn.getX(), 0, spawn.getZ());
        overworld.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        int y = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
        player.teleportTo(overworld, pos.getX() + 0.5, y + 1, pos.getZ() + 0.5,
                player.getYRot(), player.getXRot());
        overworld.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, y + 1.2, pos.getZ() + 0.5,
                30, 0.3, 0.6, 0.3, 0.2);
        player.displayClientMessage(Component.literal("你回到有风的那一侧。"), true);
    }

    /** 把落点附近清出 1×3 的空位，免得门卡在石头里。 */
    private static void clearAround(ServerLevel level, BlockPos pos) {
        for (int dy = 0; dy < 3; dy++) {
            BlockPos p = pos.above(dy);
            if (!level.getBlockState(p).isAir()) {
                level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
            }
        }
        if (level.getBlockState(pos.below()).isAir()) {
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        }
    }

    /** 供命令 / 测试用：直接把玩家丢到第 index 个群系落点，跳过解锁判定。 */
    public static void forceEnter(ServerPlayer player, int index) {
        SFProgress progress = RuinCoreEvents.progress(player.server.overworld());
        progress.unlockPortal(portalId(index));
        enter(player, index);
    }

    public static int indexOf(Level level, BlockPos pos) {
        return level.getBlockState(pos).getValue(sf.bridge.block.FrontierPortalBlock.BOSS);
    }

    public static Direction facing(ServerPlayer player) {
        return player.getDirection();
    }
}
