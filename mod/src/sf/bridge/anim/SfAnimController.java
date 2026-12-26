package sf.bridge.anim;

import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * 统一的动作控制器：把 {@link SfAnimState} 映射成 GeckoLib 的片段播放。
 *
 * <p>所有自定义实体共用这一个控制器，不同角色只在动画文件里写各自的片段，
 * 骨骼名一致即可复用同一套状态机。</p>
 */
public class SfAnimController extends AnimationController<SfAnimated> {

    /** 片段切换的过渡 tick（约 0.2 秒），避免动作硬切。 */
    private static final int TRANSITION = 4;

    public SfAnimController(SfAnimated animatable, SfAnimMachine machine) {
        super(animatable, "sf_anim", TRANSITION, new Handler(machine));
    }

    /**
     * 状态 → 片段。循环动作用 thenLoop，单次动作用 thenPlay，
     * 死亡用 thenPlayAndHold 停在最后一帧。
     */
    private record Handler(SfAnimMachine machine) implements AnimationStateHandler<SfAnimated> {

        @Override
        public PlayState handle(AnimationState<SfAnimated> state) {
            SfAnimState desired = machine.current(state.getAnimatable());
            if (desired == null) {
                return PlayState.STOP;
            }
            RawAnimation raw = RawAnimation.begin();
            if (desired.hold()) {
                raw = raw.thenPlayAndHold(desired.clip());
            } else if (desired.loop()) {
                raw = raw.thenLoop(desired.clip());
            } else {
                raw = raw.thenPlay(desired.clip());
            }
            return state.setAndContinue(raw);
        }
    }
}
