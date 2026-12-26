package sf.bridge.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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

import java.util.List;

/**
 * 遗迹守卫（sfbridge:ruin_guardian）—— sfbridge 轻量自定义多阶段 Boss。
 *
 * 不依赖 Cataclysm；离线先落地骨架，数值（血量/攻击/召唤间隔/范围伤害）进游戏再调。
 *
 * 阶段（按当前血量比例，只升不降）：
 *  - 阶段 1：100%–60% 血量，近战追击玩家；
 *  - 阶段 2：≤60% 血量，周期召唤盗匪小怪（场上上限 3 只）；
 *  - 阶段 3：≤30% 血量，周期对身边玩家造成范围伤害。
 *
 * 阶段切换时向附近玩家播报；模型走 GeckoLib geo（简化低模）。
 */
public class RuinGuardianEntity extends Monster implements GeoEntity, SfAnimated {

    /** 进入阶段 2 的血量比例阈值。 */
    private static final double RATIO_PHASE_2 = 0.60D;
    /** 进入阶段 3 的血量比例阈值。 */
    private static final double RATIO_PHASE_3 = 0.30D;
    /** 召唤小怪冷却（tick）。 */
    private static final int SUMMON_COOLDOWN = 200;
    /** 范围伤害冷却（tick）。 */
    private static final int AOE_COOLDOWN = 100;
    /** 场上召唤小怪上限。 */
    private static final int MAX_MINIONS = 3;
    /** 范围伤害半径（格）。 */
    private static final double AOE_RADIUS = 4.0D;
    /** 范围伤害数值。 */
    private static final float AOE_DAMAGE = 4.0F;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** 动作状态机。 */
    private final SfAnimMachine anim = new SfAnimMachine(this);
    /** 专属技 A/B 交替计数。 */
    private int skillFlip;

    /** 当前阶段 1–3（瞬态，重生后按血量重算）。 */
    private int phase = 1;
    private int summonCooldown;
    private int aoeCooldown;

    public RuinGuardianEntity(EntityType<? extends RuinGuardianEntity> type, Level level) {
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

    /** 动作同步字段：召唤 / 范围技需要跨端播放。 */
    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        SfAnimData.define(builder);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    /** Boss 专属掉落表：data/sfbridge/loot_tables/entities/ruin_guardian.json。 */
    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, "entities/ruin_guardian"));
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, true));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        this.anim.tick();
        if (this.level().isClientSide) {
            return;
        }
        if (this.summonCooldown > 0) {
            this.summonCooldown--;
        }
        if (this.aoeCooldown > 0) {
            this.aoeCooldown--;
        }

        double ratio = this.getMaxHealth() <= 0 ? 1.0D : this.getHealth() / this.getMaxHealth();
        int newPhase = ratio <= RATIO_PHASE_3 ? 3 : ratio <= RATIO_PHASE_2 ? 2 : 1;
        if (newPhase > this.phase) {
            this.phase = newPhase;
            this.summonCooldown = SUMMON_COOLDOWN;
            this.aoeCooldown = AOE_COOLDOWN;
            this.skillFlip++;
            this.sfPlay(this.skillFlip % 2 == 1 ? SfAnimState.SKILL_A : SfAnimState.SKILL_B);
            broadcast(switch (newPhase) {
                case 3 -> "遗迹守卫全力反扑！（最终阶段）";
                case 2 -> "遗迹守卫被激怒了！（第二阶段）";
                default -> "遗迹守卫发起攻击！";
            });
        }

        if (this.phase >= 2) {
            trySummonMinion();
        }
        if (this.phase == 3) {
            tryAreaDamage();
        }
    }

    /** 阶段 2 起：周期在身边召唤一只盗匪小怪，场上不超过上限。 */
    private void trySummonMinion() {
        if (this.summonCooldown > 0 || SFEntities.BANDIT_TYPE == null) {
            return;
        }
        AABB box = this.getBoundingBox().inflate(16.0D);
        List<BanditEntity> minions = this.level().getEntitiesOfClass(BanditEntity.class, box);
        if (minions.size() >= MAX_MINIONS) {
            return;
        }
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos spawn = this.blockPosition().offset(
                this.random.nextInt(5) - 2, 0, this.random.nextInt(5) - 2);
        SFEntities.BANDIT_TYPE.spawn(serverLevel, spawn, MobSpawnType.MOB_SUMMONED);
        this.summonCooldown = SUMMON_COOLDOWN;
        this.sfPlay(SfAnimState.SUMMON);
    }

    /** 阶段 3：周期对半径内玩家造成范围伤害。 */
    private void tryAreaDamage() {
        if (this.aoeCooldown > 0) {
            return;
        }
        this.sfPlay(SfAnimState.PULSE);
        AABB box = this.getBoundingBox().inflate(AOE_RADIUS);
        List<Player> players = this.level().getEntitiesOfClass(Player.class, box);
        for (Player player : players) {
            if (player.isAlive()) {
                player.hurt(this.level().damageSources().mobAttack(this), AOE_DAMAGE);
            }
        }
        this.aoeCooldown = AOE_COOLDOWN;
    }

    /** 向 16 格内的在线玩家播报阶段文案（actionbar）。 */
    private void broadcast(String message) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        List<ServerPlayer> nearby = serverLevel.getPlayers(p -> p.distanceTo(this) < 16.0D);
        for (ServerPlayer player : nearby) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(message), true);
        }
    }

    @Override
    public Vec3 getLeashOffset() {
        return super.getLeashOffset();
    }
}
