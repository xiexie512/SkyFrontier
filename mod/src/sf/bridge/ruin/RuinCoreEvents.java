package sf.bridge.ruin;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import sf.bridge.SFBridge;
import sf.bridge.block.SFBlocks;
import sf.bridge.entity.SFEntities;
import sf.bridge.entity.boss.BossProfile;
import sf.bridge.entity.boss.SFBosses;
import sf.bridge.entity.boss.SfBossEntity;

import java.util.List;

/**
 * 18.2 遗迹核心：上交钥匙 → 在遗迹深处召唤 Boss；打赢过之后再上交 → 把它叫回来。
 *
 * <p>交互：手持钥匙右键 {@code sfbridge:ruin_core}，消耗 1 把。</p>
 * <ul>
 *   <li>没打赢过：召唤对应 Boss；同一处已有活着的 Boss 时不重复召唤（钥匙不消耗）；</li>
 *   <li>已经打赢过：再次召唤（复活），本次击杀的额外奖励降档；</li>
 *   <li>Boss 死亡：{@link SFProgress} 记一次，首杀额外掉落 + 解锁对应的门。</li>
 * </ul>
 */
@EventBusSubscriber(modid = SFBridge.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class RuinCoreEvents {

    /** 首杀额外奖励：几块铁 + 一颗钻石（在战利品表之外补发）。 */
    private static final int FIRST_KILL_IRON = 3;

    private RuinCoreEvents() {
    }

    @SubscribeEvent
    public static void onUseCore(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide) {
            return;
        }
        if (!level.getBlockState(event.getPos()).is(SFBlocks.RUIN_CORE_BLOCK)) {
            return;
        }
        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        String bossId = SFBossKeys.bossIdOf(held);
        if (bossId == null) {
            player.displayClientMessage(Component.literal("§7核心凹着一个钥匙孔。"), true);
            return;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        BlockPos pos = event.getPos();
        SFProgress progress = progress(serverLevel);
        boolean defeated = progress.everDefeated(bossId);

        // 同一处已有活着的这一位：不重复召唤，也不扣钥匙。
        List<SfBossEntity> nearby = serverLevel.getEntitiesOfClass(SfBossEntity.class,
                new net.minecraft.world.phys.AABB(pos).inflate(32.0D),
                boss -> {
                    BossProfile profile = SFBosses.profileOf(boss.getType());
                    return profile != null && profile.id().equals(bossId);
                });
        if (!nearby.isEmpty()) {
            player.displayClientMessage(Component.literal("§7它还在里面。"), true);
            return;
        }

        Entity spawned = spawnBoss(serverLevel, pos, bossId);
        if (spawned == null) {
            player.displayClientMessage(Component.literal("§c这处遗迹没有回应。"), true);
            return;
        }

        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        String name = bossId.equals("ruin_guardian") ? "遗迹守卫" : profileName(bossId);
        String tail = defeated ? "§7门里有人应了一声，还是那一个。" : "§e深处有什么站起来了。";
        serverLevel.getServer().getPlayerList().broadcastSystemMessage(
                Component.literal("§8[" + SFBossKeys.ruinNameOf(held) + "] §f" + player.getName().getString()
                        + " 把钥匙放进了钥匙孔，" + name + " 走了出来。" + tail), false);
    }

    /** 按 bossId 生成；找不到对应实体返回 null。 */
    private static Entity spawnBoss(ServerLevel level, BlockPos pos, String bossId) {
        EntityType<?> type;
        if ("ruin_guardian".equals(bossId)) {
            type = SFEntities.GUARDIAN_TYPE;
        } else {
            BossProfile profile = null;
            for (BossProfile candidate : BossProfile.values()) {
                if (candidate.id().equals(bossId)) {
                    profile = candidate;
                    break;
                }
            }
            if (profile == null) {
                return null;
            }
            type = SFBosses.TYPES.get(profile);
        }
        if (type == null) {
            return null;
        }
        Entity entity = type.create(level);
        if (entity == null) {
            return null;
        }
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 1.0D;
        double z = pos.getZ() + 0.5D;
        entity.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
        if (entity instanceof Mob mob) {
            mob.setPersistenceRequired();
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.TRIGGERED, null);
        }
        level.addFreshEntity(entity);
        return entity;
    }

    @SubscribeEvent
    public static void onBossDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim == null || victim.level().isClientSide) {
            return;
        }
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        String bossId = bossIdOf(victim);
        if (bossId == null) {
            return;
        }
        SFProgress progress = progress(level);
        int count = progress.recordKill(bossId);
        boolean first = count == 1;

        if (first) {
            // 首杀：在战利品表之外再补一份，第二次及以后不给。
            drop(level, victim, new ItemStack(Items.IRON_INGOT, FIRST_KILL_IRON));
            drop(level, victim, new ItemStack(Items.DIAMOND, 1));
            progress.unlockPortal(portalId(bossId));
            level.getServer().getPlayerList().broadcastSystemMessage(
                    Component.literal("§6第一次。" + displayName(bossId) + " 的名字从墙上掉了下来，落在你脚边。"
                            + "某扇门后，有一处地方亮了一点。"), false);
        } else {
            level.getServer().getPlayerList().broadcastSystemMessage(
                    Component.literal("§7又一次。" + displayName(bossId) + " 回到原来的位置，什么也没多说。"), false);
        }
    }

    private static String bossIdOf(LivingEntity entity) {
        if (entity instanceof SfBossEntity) {
            BossProfile profile = SFBosses.profileOf(entity.getType());
            return profile == null ? null : profile.id();
        }
        if (entity.getType() == SFEntities.GUARDIAN_TYPE) {
            return "ruin_guardian";
        }
        return null;
    }

    private static String displayName(String bossId) {
        if ("ruin_guardian".equals(bossId)) {
            return "遗迹守卫";
        }
        return profileName(bossId);
    }

    private static String profileName(String bossId) {
        for (BossProfile profile : BossProfile.values()) {
            if (profile.id().equals(bossId)) {
                return profile.zh();
            }
        }
        return bossId;
    }

    public static String portalId(String bossId) {
        return "portal_" + bossId;
    }

    private static void drop(ServerLevel level, LivingEntity at, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, at.getX(), at.getY() + 0.5D, at.getZ(), stack);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    public static SFProgress progress(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(SFProgress.FACTORY, SFProgress.FILE_ID);
    }
}
