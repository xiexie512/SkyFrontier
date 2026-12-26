package sf.bridge.anim;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * 动作状态机：决定「这一刻该播哪个片段」。
 *
 * <p>优先级：单次动作（技能 / 召唤 / 范围技 / 普攻） &gt; 死亡 &gt; 受击 &gt; 环境移动 &gt; 待机。
 * 单次动作播完自动回到基础层，不需要手写复位。</p>
 *
 * <p>服务端触发的动作用实体同步数据广播（见 {@link SfAnimData}），
 * 客户端只做镜像读取，不反向写。</p>
 */
public final class SfAnimMachine {

    private final SfAnimated owner;

    private SfAnimState oneShot;
    private int remaining;
    private boolean lastSwing;
    /** 客户端镜像用的上次同步值，避免每 tick 重复解析。 */
    private int lastCode = -1;

    public SfAnimMachine(SfAnimated owner) {
        this.owner = owner;
    }

    /** 播放单次动作；服务端写同步数据，客户端调用只影响本地。 */
    public void play(SfAnimState state) {
        if (state == null) {
            return;
        }
        this.oneShot = state;
        this.remaining = Math.max(state.ticks(), state.loop() ? 20 : 1);
        Entity e = owner.sfEntity();
        if (!e.level().isClientSide) {
            e.getEntityData().set(SfAnimData.ONE_SHOT, state.code());
            e.getEntityData().set(SfAnimData.REMAIN, this.remaining);
        }
    }

    /** 每 tick 推进：扣减剩余时间、镜像同步值、识别挥击起点。 */
    public void tick() {
        Entity e = owner.sfEntity();
        if (e == null) {
            return;
        }
        if (e.level().isClientSide) {
            int code = e.getEntityData().get(SfAnimData.ONE_SHOT);
            int rem = e.getEntityData().get(SfAnimData.REMAIN);
            if (code != lastCode) {
                lastCode = code;
                this.oneShot = SfAnimState.byCode(code);
            }
            this.remaining = rem;
            if (this.remaining <= 0 && (this.oneShot == null || !this.oneShot.hold())) {
                this.oneShot = null;
            }
        } else if (this.remaining > 0) {
            this.remaining--;
            if (this.remaining <= 0 && (this.oneShot == null || !this.oneShot.hold())) {
                this.oneShot = null;
            }
        }

        if (e instanceof LivingEntity le) {
            boolean sw = le.swinging;
            if (sw && !lastSwing && !le.isDeadOrDying() && !busy()) {
                play(SfAnimState.ATTACK);
            }
            lastSwing = sw;
        }
    }

    /** 是否有单次动作在进行。 */
    public boolean busy() {
        return oneShot != null && remaining > 0;
    }

    /** 当前该播的状态。 */
    public SfAnimState current(SfAnimated self) {
        if (busy()) {
            return oneShot;
        }
        return SfPose.base(self);
    }

    /** 当前单次动作（无则 null）。 */
    public SfAnimState oneShot() {
        return busy() ? oneShot : null;
    }

    /** 清空（重生 / 传送后使用）。 */
    public void reset() {
        this.oneShot = null;
        this.remaining = 0;
        this.lastSwing = false;
    }
}
