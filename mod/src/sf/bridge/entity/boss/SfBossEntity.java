package sf.bridge.entity.boss;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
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

/**
 * 18.3 通用守护者 Boss：九位守护者共用一套阶段机，差异全在 {@link BossProfile}。
 *
 * <p>阶段（按血量比例，只升不降）：</p>
 * <ul>
 *   <li>阶段 1（100%–60%）：近战追击；</li>
 *   <li>阶段 2（≤60%）：按 profile 周期召唤小怪，场上不超过 profile.minionCap；</li>
 *   <li>阶段 3（≤30%）：周期对半径内玩家造成 profile.aoeDamage 范围伤害。</li>
 * </ul>
 *
 * <p>阶段切换向附近玩家播报，并带上守护者称号，方便玩家在剧情里对上人。</p>
 */
public class SfBossEntity extends Monster implements GeoEntity, SfAnimated {

    private static final int SUMMON_COOLDOWN = 200;
    private static final int AOE_COOLDOWN = 100;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** 动作状态机（模型动作，与战斗数值解耦）。 */
    private final SfAnimMachine anim = new SfAnimMachine(this);
    /** 专属技 A/B 交替计数。 */
    private int skillFlip;

    private int phase = 1;
    private int summonCooldown;
    private int aoeCooldown;

    public SfBossEntity(EntityType<? extends SfBossEntity> type, Level level) {
        super(type, level);
    }

    public BossProfile profile() {
        BossProfile p = SFBosses.profileOf(this.getType());
        return p == null ? BossProfile.STONE_MASON : p;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar registrar) {
        registrar.add(new SfAnimController(this, this.anim));
    }

    @Override
    public SfAnimMachine sfAnim() {
        return this.anim;
    }

    /** 动作同步字段：召唤 / 范围脉冲 / 专属技需要跨端播放。 */
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        SfAnimData.define(builder);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, "entities/" + profile().id()));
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
        BossProfile profile = profile();
        if (this.summonCooldown > 0) {
            this.summonCooldown--;
        }
        if (this.aoeCooldown > 0) {
            this.aoeCooldown--;
        }

        double ratio = this.getMaxHealth() <= 0 ? 1.0D : this.getHealth() / this.getMaxHealth();
        int newPhase = ratio <= BossProfile.PHASE_3 ? 3 : ratio <= BossProfile.PHASE_2 ? 2 : 1;
        if (newPhase > this.phase) {
            this.phase = newPhase;
            this.summonCooldown = SUMMON_COOLDOWN;
            this.aoeCooldown = AOE_COOLDOWN;
            broadcast(switch (newPhase) {
                case 3 -> profile.zh() + "把最后一段力气也用上了。";
                case 2 -> profile.zh() + "退了一步，又叫来了人。";
                default -> profile.zh() + "站了起来。";
            });
            // 阶段切换：专属技 A/B 交替，给战斗一个明确的动作信号
            this.skillFlip++;
            this.sfPlay(this.skillFlip % 2 == 1 ? SfAnimState.SKILL_A : SfAnimState.SKILL_B);
        }

        if (this.phase >= 2 && this.summonCooldown <= 0) {
            this.summonCooldown = SUMMON_COOLDOWN;
            summonMinion(profile);
        }
        if (this.phase >= 3 && this.aoeCooldown <= 0) {
            this.aoeCooldown = AOE_COOLDOWN;
            pulse(profile);
        }
    }

    private void summonMinion(BossProfile profile) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        ResourceLocation rl = ResourceLocation.tryParse(profile.minionId());
        if (rl == null) {
            return;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(rl);
        if (type == null) {
            return;
        }
        int alive = level.getEntitiesOfClass(Mob.class,
                new AABB(this.blockPosition()).inflate(16.0D),
                mob -> mob.getType() == type && mob.isAlive()).size();
        if (alive >= profile.minionCap()) {
            return;
        }
        Entity spawned = type.create(level);
        if (spawned instanceof Mob mob) {
            mob.moveTo(this.getX() + (this.random.nextDouble() - 0.5D) * 3.0D,
                    this.getY() + 0.5D,
                    this.getZ() + (this.random.nextDouble() - 0.5D) * 3.0D,
                    this.random.nextFloat() * 360.0F, 0.0F);
            if (this.getTarget() != null) {
                mob.setTarget(this.getTarget());
            }
            level.addFreshEntity(mob);
            // 召唤动作：前摇期间就把手抬起来，客户端同步播放
            this.sfPlay(SfAnimState.SUMMON);
        }
    }

    private void pulse(BossProfile profile) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        this.sfPlay(SfAnimState.PULSE);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class,
                new AABB(this.blockPosition()).inflate(profile.aoeRadius()))) {
            player.hurt(this.damageSources().mobAttack(this), profile.aoeDamage());
        }
    }

    private void broadcast(String message) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        for (ServerPlayer player : level.getPlayers(p -> p.distanceToSqr(this) < 64.0D * 64.0D)) {
            player.displayClientMessage(Component.literal(message), false);
        }
    }
}
