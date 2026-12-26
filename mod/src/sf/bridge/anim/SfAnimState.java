package sf.bridge.anim;

import javax.annotation.Nullable;

/**
 * 动作状态（RPG 动作游戏口径）。
 *
 * <p>每个状态对应一份同名动画片段（实体：{@code animations/entity/&lt;id&gt;.animation.json}，
 * 玩家：{@code player_animations/&lt;clip&gt;.json}）。</p>
 *
 * <p>分层口径：</p>
 * <ul>
 *   <li>基础层：{@link #IDLE} {@link #WALK} {@link #RUN} {@link #JUMP} {@link #FALL} {@link #SWIM}；</li>
 *   <li>战斗层：{@link #ATTACK} {@link #BLOCK} {@link #DODGE} {@link #HURT} {@link #DEATH}；</li>
 *   <li>职业层：{@link #MINE} {@link #BOW} {@link #CAST} {@link #SIT} {@link #WAVE}；</li>
 *   <li>技能层：{@link #SUMMON} {@link #PULSE} {@link #SKILL_A} {@link #SKILL_B}。</li>
 * </ul>
 *
 * <p>{@link #hold()} 为真时播完停在最后一帧（只有死亡）。</p>
 */
public enum SfAnimState {

    IDLE("idle", true, 0, false),
    WALK("walk", true, 0, false),
    RUN("run", true, 0, false),
    JUMP("jump", false, 8, false),
    FALL("fall", true, 0, false),
    SWIM("swim", true, 0, false),
    ATTACK("attack", false, 10, false),
    BLOCK("block", true, 0, false),
    DODGE("dodge", false, 8, false),
    HURT("hurt", false, 7, false),
    DEATH("death", false, 20, true),
    MINE("mine", true, 0, false),
    BOW("bow", true, 0, false),
    CAST("cast", false, 16, false),
    SIT("sit", true, 0, false),
    WAVE("wave", false, 20, false),
    SUMMON("summon", false, 18, false),
    PULSE("pulse", false, 22, false),
    SKILL_A("skill_a", false, 24, false),
    SKILL_B("skill_b", false, 24, false);

    private final String clip;
    private final boolean loop;
    private final int ticks;
    private final boolean hold;

    SfAnimState(String clip, boolean loop, int ticks, boolean hold) {
        this.clip = clip;
        this.loop = loop;
        this.ticks = ticks;
        this.hold = hold;
    }

    /** 动画片段名。 */
    public String clip() {
        return clip;
    }

    /** 是否循环播放。 */
    public boolean loop() {
        return loop;
    }

    /** 单次动作持续 tick；循环动作返回 0。 */
    public int ticks() {
        return ticks;
    }

    /** 播完是否停住（死亡）。 */
    public boolean hold() {
        return hold;
    }

    /** 是否属于战斗/技能动作（优先级高于移动）。 */
    public boolean isAction() {
        switch (this) {
            case ATTACK, BLOCK, DODGE, HURT, DEATH, SUMMON, PULSE, SKILL_A, SKILL_B, CAST -> {
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /** 网络同步用的序号 +1 编码（0 表示无动作）。 */
    public int code() {
        return ordinal() + 1;
    }

    /** 与 {@link #code()} 对应的反解；0 或越界返回 null。 */
    @Nullable
    public static SfAnimState byCode(int code) {
        if (code <= 0 || code > values().length) {
            return null;
        }
        return values()[code - 1];
    }
}
