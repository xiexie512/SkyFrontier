package sf.bridge.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.syncher.SynchedEntityData;
import sf.bridge.SFBridge;
import sf.bridge.anim.SfAnimController;
import sf.bridge.anim.SfAnimData;
import sf.bridge.anim.SfAnimMachine;
import sf.bridge.anim.SfAnimState;
import sf.bridge.anim.SfAnimated;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * 孩子（sfbridge:child）—— 独立自定义被动同伴实体。
 *
 * 双重身份：
 *  - 野生孩子：无主人，地表缓慢游荡；
 *  - 招募同伴：被玩家招募后跟随该玩家，按等级提升移动速度；等级 ≥2 可护主战斗，
 *    等级越高攻击性越强；夜晚原地休息、不接战。
 *
 * 主人 UUID 与等级写入实体持久化数据（随存档保留）；瞬态缓存玩家引用，重进世界后按 UUID 恢复。
 * 模型走 GeckoLib geo，不套用原版村民 / 僵尸模型。
 */
public class ChildEntity extends PathfinderMob implements GeoEntity, SfAnimated {

    /** 持久化数据 key：主人 UUID。 */
    private static final String TAG_OWNER = "sf_owner";
    /** 持久化数据 key：同伴等级 1–3。 */
    private static final String TAG_LEVEL = "sf_companion_level";

    /** 夜间是否已静止（避免每 tick 重复停路）。 */
    private boolean nightResting;
    /** 瞬态主人引用，重进世界后按 UUID 恢复。 */
    private transient Player cachedOwner;
    /** GeckoLib 动画实例缓存。 */
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** 动作状态机。 */
    private final SfAnimMachine anim = new SfAnimMachine(this);

    public ChildEntity(EntityType<? extends ChildEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar registrar) {
        registrar.add(new SfAnimController(this, this.anim));
    }

    @Override
    public SfAnimMachine sfAnim() {
        return this.anim;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        SfAnimData.define(builder);
    }

    /**
     * 夜间原地休息：站着不动时切到坐姿动作，白天恢复。
     * 服务端与客户端都用世界时间判定，保证两边表现一致。
     */
    @Override
    public SfAnimState sfBaseOverride() {
        long time = this.level().getDayTime() % 24000L;
        boolean night = time >= 12000L && time < 24000L;
        if (night && this.getDeltaMovement().horizontalDistanceSqr() < 5.0E-4D) {
            return SfAnimState.SIT;
        }
        return null;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    /** 孩子专属掉落表：data/sfbridge/loot_tables/entities/child.json。 */
    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, "entities/child"));
    }

    // ===================== 同伴状态 =====================

    /** 是否为已招募同伴。 */
    public boolean isCompanion() {
        return this.getPersistentData().hasUUID(TAG_OWNER);
    }

    /** 主人 UUID（持久化数据读取）；非同伴返回 null。 */
    public UUID getOwnerUuid() {
        return this.getPersistentData().hasUUID(TAG_OWNER)
                ? this.getPersistentData().getUUID(TAG_OWNER) : null;
    }

    /** 同伴等级（1–3）；非同伴返回 0。 */
    public int getCompanionLevel() {
        return this.getPersistentData().getInt(TAG_LEVEL);
    }

    /** 绑定主人与等级。 */
    public void setCompanion(Player owner, int level) {
        this.getPersistentData().putUUID(TAG_OWNER, owner.getUUID());
        this.getPersistentData().putInt(TAG_LEVEL, level);
        this.cachedOwner = owner;
        // 被招募：挥手示意，服务端同步到所有客户端
        this.sfPlay(SfAnimState.WAVE);
    }

    /** 解析当前主人；服务端生效，客户端返回 null。 */
    public Player resolveOwner() {
        if (this.level().isClientSide) {
            return null;
        }
        if (!this.getPersistentData().hasUUID(TAG_OWNER)) {
            return null;
        }
        UUID id = this.getPersistentData().getUUID(TAG_OWNER);
        if (this.cachedOwner != null && id.equals(this.cachedOwner.getUUID()) && this.cachedOwner.isAlive()) {
            return this.cachedOwner;
        }
        if (this.level() instanceof ServerLevel serverLevel) {
            List<ServerPlayer> found = serverLevel.getPlayers(p -> id.equals(p.getUUID()));
            this.cachedOwner = found.isEmpty() ? null : found.get(0);
        }
        return this.cachedOwner;
    }

    /** 按等级取跟随移动速度系数。 */
    private static double speedForLevel(int level) {
        return switch (level) {
            case 2 -> 0.70D;
            case 3 -> 0.85D;
            default -> 0.55D;
        };
    }

    // ===================== AI 目标 =====================

    /** 可被同伴攻击的敌对目标：仅原版怪物，排除玩家 / 村民 / 同伴自身。 */
    private static final Predicate<LivingEntity> HOSTILE_TARGET = target ->
            target instanceof Monster && target.isAlive();

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FollowCompanionGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(3, new RandomStrollGoal(this, 0.5D));
        // 护主 / 反击目标：仅同伴实体生效；野生孩子保持被动。
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new GuardOwnerTargetGoal(this));
    }

    /**
     * NPC 昼夜排班：白天缓慢游荡或跟随；夜晚停止移动、原地休息。
     * 时段判定按世界时间（0–11999 白天，12000–23999 夜晚），仅服务端生效。
     */
    @Override
    public void tick() {
        super.tick();
        this.anim.tick();
        if (this.level().isClientSide) {
            return;
        }
        boolean night = this.level().getDayTime() % 24000 >= 12000;
        if (night && !nightResting) {
            this.getNavigation().stop();
            nightResting = true;
        } else if (!night) {
            nightResting = false;
        }
    }

    @Override
    public Vec3 getLeashOffset() {
        return super.getLeashOffset();
    }

    /**
     * 同伴跟随目标：
     *  - 与主人距离 ≤ 8 格：停留并面向主人；
     *  - 8–20 格：导航跟随；
     *  - > 20 格：直接传送至主人附近；
     *  - 夜晚原地休息，不跟随。
     */
    private static class FollowCompanionGoal extends Goal {

        private final ChildEntity mob;

        FollowCompanionGoal(ChildEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return this.mob.isCompanion() && this.mob.resolveOwner() != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            Player owner = this.mob.resolveOwner();
            if (owner == null) {
                return;
            }
            boolean night = this.mob.level().getDayTime() % 24000 >= 12000;
            if (night) {
                this.mob.getNavigation().stop();
                return;
            }
            double distSqr = this.mob.distanceToSqr(owner);
            double speed = speedForLevel(this.mob.getCompanionLevel());
            if (distSqr > 400.0D) {
                // > 20 格：传送至主人附近
                this.mob.moveTo(owner.getX(), owner.getY(), owner.getZ(), this.mob.getYRot(), this.mob.getXRot());
            } else if (distSqr > 64.0D) {
                // > 8 格：导航跟随
                this.mob.getNavigation().moveTo(owner, speed);
            } else {
                this.mob.getNavigation().stop();
                this.mob.getLookControl().setLookAt(owner, 10.0F, this.mob.getMaxHeadXRot());
            }
        }
    }

    /**
     * 护主目标（按等级递进）：
     *  - 1 级：不主动寻敌，仅在被攻击时反击（见 {@link HurtByTargetGoal}）；
     *  - 2 级：反击主人最近的攻击者；
     *  - 3 级：主动搜寻主人附近 12 格内的怪物护主。
     * 夜晚原地休息不接战；野生（无主人）不接战。
     */
    private static class GuardOwnerTargetGoal extends NearestAttackableTargetGoal<LivingEntity> {

        private final ChildEntity mob;

        GuardOwnerTargetGoal(ChildEntity mob) {
            super(mob, LivingEntity.class, 12, true, false, HOSTILE_TARGET);
            this.mob = mob;
        }

        @Override
        public boolean canUse() {
            if (!this.mob.isCompanion()) {
                return false;
            }
            boolean night = this.mob.level().getDayTime() % 24000 >= 12000;
            if (night) {
                return false;
            }
            Player owner = this.mob.resolveOwner();
            if (owner == null) {
                return false;
            }
            int level = this.mob.getCompanionLevel();
            if (level < 2) {
                return false;
            }
            if (level == 2) {
                LivingEntity threat = owner.getLastHurtByMob();
                if (threat == null || !HOSTILE_TARGET.test(threat)) {
                    return false;
                }
                this.mob.setTarget(threat);
                return true;
            }
            return super.canUse();
        }
    }
}
