package sf.bridge.physics.bond;

/**
 * 黏合材料（11.12）：黏液球、蜂蜜瓶、强力胶。
 *
 * <p>三种材料的硬度保留率、韧性系数与固化时间各不相同：
 * 强力胶最硬但脆，黏液球软而韧，蜂蜜居中且最慢。玩家按需取舍，
 * 而不是无脑用最强的那种。</p>
 */
public enum BinderType {

    /** 黏液球：硬度保留最低，韧性最好，固化中等。 */
    SLIME_BALL("minecraft:slime_ball", 0.55f, 0.52f, 40),
    /** 蜂蜜瓶：硬度与韧性都居中，固化最慢。 */
    HONEY_BOTTLE("minecraft:honey_bottle", 0.68f, 0.61f, 120),
    /** 强力胶（自制物品）：保留率最高，但韧性最差。 */
    STRONG_GLUE("sfbridge:strong_glue", 0.92f, 0.84f, 20);

    private final String itemId;
    private final float hardnessRetention;
    private final float toughnessFactor;
    private final int cureTicks;

    BinderType(String itemId, float hardnessRetention, float toughnessFactor, int cureTicks) {
        this.itemId = itemId;
        this.hardnessRetention = hardnessRetention;
        this.toughnessFactor = toughnessFactor;
        this.cureTicks = cureTicks;
    }

    public String itemId() {
        return itemId;
    }

    /** 黏合后能保留原硬度的比例。 */
    public float hardnessRetention() {
        return hardnessRetention;
    }

    /** 黏合后材料的韧性系数（越大越抗破损）。 */
    public float toughnessFactor() {
        return toughnessFactor;
    }

    /** 固化所需刻数（20 刻 = 1 秒）。 */
    public int cureTicks() {
        return cureTicks;
    }

    /** 按物品 ID 反查，找不到返回 null（配方解析时用）。 */
    public static BinderType byItemId(String id) {
        for (BinderType type : values()) {
            if (type.itemId.equals(id)) {
                return type;
            }
        }
        return null;
    }
}
