package sf.bridge.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.syncher.SynchedEntityData;
import sf.bridge.SFBridge;
import sf.bridge.anim.SfAnimController;
import sf.bridge.anim.SfAnimData;
import sf.bridge.anim.SfAnimMachine;
import sf.bridge.anim.SfAnimated;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * 盗匪（sfbridge:bandit）—— 独立自定义敌对实体。
 *
 * 独立于原版僵尸 / 骷髅：自有实体类型、属性、AI 目标与掉落表；模型走 GeckoLib geo。
 * 昼夜行为差异化：
 *  - 白天：巡逻游荡，不主动寻敌；被玩家攻击后仍会反击（受击目标全天保留）；
 *  - 夜晚：主动追击并近战攻击玩家。
 */
public class BanditEntity extends Monster implements GeoEntity, SfAnimated {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** 动作状态机。 */
    private final SfAnimMachine anim = new SfAnimMachine(this);

    public BanditEntity(EntityType<? extends BanditEntity> type, Level level) {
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

    @Override
    public void tick() {
        super.tick();
        this.anim.tick();
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    /** 盗匪专属掉落表：data/sfbridge/loot_tables/entities/bandit.json。 */
    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, "entities/bandit"));
    }

    @Override
    public Vec3 getLeashOffset() {
        return super.getLeashOffset();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, true));
        // 白天在出生锚点附近半径内巡逻，离开锚点过远则返回；接战期间让位给近战目标。
        this.goalSelector.addGoal(2, new PatrolGoal(this, 0.6D, 8, 16));
        // 白天警戒：注视附近路过玩家；空闲时环顾四周。夜晚追击由上方近战目标接管。
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        // 全天：被攻击后反击
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // 仅夜晚：主动追击玩家
        this.targetSelector.addGoal(2, new NightAttackPlayerGoal(this));
    }

    /**
     * 锚点半径巡逻：以首次激活位置为 home，在 radius 内随机游走；
     * 超出 returnRadius 则掉头回家；有攻击目标或冷却中时不启用。
     */
    private static class PatrolGoal extends Goal {

        private final BanditEntity mob;
        private final double speed;
        private final int radius;
        private final int returnRadius;
        private BlockPos home;
        private BlockPos targetPos;
        private int cooldown;

        PatrolGoal(BanditEntity mob, double speed, int radius, int returnRadius) {
            this.mob = mob;
            this.speed = speed;
            this.radius = radius;
            this.returnRadius = returnRadius;
        }

        @Override
        public boolean canUse() {
            if (this.mob.getTarget() != null) {
                return false;
            }
            if (this.cooldown > 0) {
                return false;
            }
            if (this.home == null) {
                this.home = this.mob.blockPosition();
            }
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return this.mob.getTarget() == null && this.targetPos != null
                    && !this.mob.getNavigation().isDone();
        }

        @Override
        public void start() {
            if (this.home == null) {
                this.home = this.mob.blockPosition();
            }
            BlockPos here = this.mob.blockPosition();
            if (here.distManhattan(this.home) > this.returnRadius) {
                this.targetPos = this.home;
            } else {
                int dx = this.mob.getRandom().nextInt(2 * this.radius + 1) - this.radius;
                int dz = this.mob.getRandom().nextInt(2 * this.radius + 1) - this.radius;
                this.targetPos = this.home.offset(dx, 0, dz);
            }
            this.mob.getNavigation().moveTo(
                    this.targetPos.getX() + 0.5D, this.targetPos.getY(),
                    this.targetPos.getZ() + 0.5D, this.speed);
        }

        @Override
        public void stop() {
            this.targetPos = null;
            this.mob.getNavigation().stop();
            this.cooldown = 60 + this.mob.getRandom().nextInt(60);
        }

        @Override
        public void tick() {
            if (this.cooldown > 0) {
                this.cooldown--;
            }
        }
    }

    /** 夜晚才激活的玩家追击目标；白天退回巡逻，不主动寻敌。 */
    private static class NightAttackPlayerGoal extends NearestAttackableTargetGoal<Player> {

        private final BanditEntity bandit;

        NightAttackPlayerGoal(BanditEntity bandit) {
            super(bandit, Player.class, true);
            this.bandit = bandit;
        }

        @Override
        public boolean canUse() {
            boolean night = this.bandit.level().getDayTime() % 24000 >= 12000;
            return night && super.canUse();
        }
    }
}
