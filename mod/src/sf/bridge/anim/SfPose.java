package sf.bridge.anim;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * 基础层推导：把实体此刻的物理状态翻译成移动/受击/死亡动作。
 *
 * <p>只读实体自身字段（{@code hurtTime}、{@code onGround}、速度、是否在水里），
 * 双端一致，不需要额外同步。</p>
 */
public final class SfPose {

    private SfPose() {
    }

    public static SfAnimState base(SfAnimated owner) {
        Entity e = owner.sfEntity();
        LivingEntity living = e instanceof LivingEntity le ? le : null;

        if (living != null) {
            if (living.isDeadOrDying()) {
                return SfAnimState.DEATH;
            }
            if (living.hurtTime > 0) {
                return SfAnimState.HURT;
            }
        }

        SfAnimState override = owner.sfBaseOverride();
        if (override != null) {
            return override;
        }

        if (e.isInWater()) {
            return SfAnimState.SWIM;
        }
        if (!e.onGround()) {
            return e.getDeltaMovement().y < -0.08D ? SfAnimState.FALL : SfAnimState.JUMP;
        }
        if (living != null && living.isPassenger()) {
            return SfAnimState.SIT;
        }

        double horizontal = e.getDeltaMovement().horizontalDistanceSqr();
        if (horizontal > 0.0035D) {
            boolean sprint = living != null && living.isSprinting();
            if (!sprint && e instanceof Mob mob) {
                sprint = mob.getTarget() != null && horizontal > 0.02D;
            }
            return sprint ? SfAnimState.RUN : SfAnimState.WALK;
        }
        return SfAnimState.IDLE;
    }
}
