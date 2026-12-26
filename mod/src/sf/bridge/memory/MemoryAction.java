package sf.bridge.memory;

/**
 * 19.3 / 19.5 动作注册表条目。
 *
 * <p>INSTANT 类立刻生效（预取开关、远处 AI、历史缓存）；
 * GRADUAL 类涉及资源重载（视距、实体距离），只提示不硬切。</p>
 */
public enum MemoryAction {
    PREFETCH_OFF("关闭后台预取", Kind.INSTANT),
    DISTANT_AI_PAUSE("暂停远处 NPC 完整 AI 与排班", Kind.INSTANT),
    HISTORY_CACHE_TRIM("裁剪历史对话/任务库缓存", Kind.INSTANT),
    VIEW_DISTANCE_DOWN("降低视距（需重载资源，提示）", Kind.GRADUAL),
    ENTITY_DISTANCE_DOWN("缩短实体计算距离（需重载资源，提示）", Kind.GRADUAL),
    WARM_RING_SHRINK("温区停止扩容，只留摘要", Kind.INSTANT),
    NON_COMBAT_COMPANION_PAUSE("暂停非战斗同伴寻路", Kind.INSTANT),
    RESOURCE_RESPAWN_PAUSE("暂停资源点刷新与守卫检查", Kind.INSTANT),
    DAILY_QUEST_PAUSE("暂停每日任务日结与自动生成", Kind.INSTANT),
    PARTICLES_OFF("关闭非必要环境粒子与氛围", Kind.INSTANT),
    COMBAT_CORE_KEEP("Boss 战：热区收缩为核心 3×3 + 安全边界", Kind.INSTANT),
    COMBAT_RESUME_DELAY("退出战斗后分阶段恢复后台任务", Kind.INSTANT);

    public enum Kind { INSTANT, GRADUAL }

    private final String label;
    private final Kind kind;

    MemoryAction(String label, Kind kind) {
        this.label = label;
        this.kind = kind;
    }

    public String label() {
        return label;
    }

    public Kind kind() {
        return kind;
    }
}
