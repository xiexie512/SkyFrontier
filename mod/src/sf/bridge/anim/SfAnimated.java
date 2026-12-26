package sf.bridge.anim;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoAnimatable;

import javax.annotation.Nullable;

/**
 * 可动画实体接口：把「动作状态机」挂到实体上。
 *
 * <p>实现方只需提供一台 {@link SfAnimMachine}，动作控制器
 * （{@link SfAnimController}）会自动按状态挑片段。</p>
 */
public interface SfAnimated extends GeoAnimatable {

    /** 动作状态机实例。 */
    SfAnimMachine sfAnim();

    /** 实体自身（默认强转）。 */
    default Entity sfEntity() {
        return (Entity) this;
    }

    /**
     * 基础层覆盖：返回非 null 时优先于自动推导的移动状态。
     *
     * <p>用于「孩子夜里坐着」「守护者站桩警戒」这类特例。</p>
     */
    @Nullable
    default SfAnimState sfBaseOverride() {
        return null;
    }

    /** 播放一次单次动作（技能 / 召唤 / 范围技）；服务端调用会同步到客户端。 */
    default void sfPlay(SfAnimState state) {
        sfAnim().play(state);
    }

    /** 当前动作状态（给渲染器/调试用）。 */
    default SfAnimState sfCurrentState() {
        return sfAnim().current(this);
    }

    /** 便捷：实体存活且非濒死。 */
    default boolean sfAlive() {
        Entity e = sfEntity();
        return e instanceof LivingEntity le ? le.isAlive() && !le.isDeadOrDying() : e.isAlive();
    }
}
