package sf.bridge.entity.boss;

import net.minecraft.resources.ResourceLocation;

/**
 * 18.3 十位守护者里除「遗迹守卫」外的九位：数值与人设参数集中在一处。
 *
 * <p>每位都有自己的血量/攻击/护甲/体型/贴图配色/召唤小怪/范围技半径，
 * 不再靠同一套数值换皮。模型暂时共用 {@code ruin_guardian} 的 geo（几何一致、配色不同），
 * 专属低模等美术产出后再替换。</p>
 */
public enum BossProfile {

    STONE_MASON("stone_mason", "石匠", "Stone Mason", 260.0D, 8.0D, 6.0D, 0.22D, 1.05F,
            "minecraft:zombie", 3, 4.0D, 5.0F, 0x8A8F98),
    GROVE_RANGER("grove_ranger", "巡林者", "Grove Ranger", 240.0D, 7.0D, 4.0D, 0.28D, 0.95F,
            "minecraft:stray", 4, 5.0D, 4.0F, 0x4F7A46),
    TIDE_FISHER("tide_fisher", "渔女", "Tide Fisher", 250.0D, 8.0D, 3.0D, 0.24D, 1.0F,
            "minecraft:drowned", 4, 4.5D, 5.0F, 0x3F7C8C),
    GRAVE_KEEPER("grave_keeper", "守墓人", "Grave Keeper", 300.0D, 9.0D, 7.0D, 0.20D, 1.10F,
            "minecraft:skeleton", 3, 4.0D, 6.0F, 0x5A5560),
    COURIER("courier", "信使", "Courier", 220.0D, 7.0D, 2.0D, 0.32D, 0.90F,
            "minecraft:pillager", 2, 3.5D, 4.0F, 0xB08A3E),
    ARTIFICER("artificer", "工匠", "Artificer", 280.0D, 8.0D, 6.0D, 0.22D, 1.05F,
            "minecraft:silverfish", 4, 4.0D, 5.0F, 0x9A6B3F),
    GARDENER("gardener", "园丁", "Gardener", 230.0D, 7.0D, 3.0D, 0.26D, 0.95F,
            "minecraft:cave_spider", 3, 5.0D, 4.0F, 0x6E9A4E),
    BRIDGE_WARDEN("bridge_warden", "桥卫", "Bridge Warden", 290.0D, 9.0D, 8.0D, 0.20D, 1.10F,
            "minecraft:husk", 3, 4.5D, 6.0F, 0x6B7078),
    STAR_SCHOLAR("star_scholar", "星学者", "Star Scholar", 260.0D, 8.0D, 4.0D, 0.24D, 1.0F,
            "minecraft:enderman", 2, 5.5D, 5.0F, 0x5C5FA8);

    /** 进入阶段 2 / 阶段 3 的血量比例。 */
    public static final double PHASE_2 = 0.60D;
    public static final double PHASE_3 = 0.30D;

    private final String id;
    private final String zh;
    private final String en;
    private final double maxHealth;
    private final double attackDamage;
    private final double armor;
    private final double speed;
    private final float scale;
    private final String minionId;
    private final int minionCap;
    private final double aoeRadius;
    private final float aoeDamage;
    private final int tint;

    BossProfile(String id, String zh, String en, double maxHealth, double attackDamage, double armor,
                double speed, float scale, String minionId, int minionCap, double aoeRadius,
                float aoeDamage, int tint) {
        this.id = id;
        this.zh = zh;
        this.en = en;
        this.maxHealth = maxHealth;
        this.attackDamage = attackDamage;
        this.armor = armor;
        this.speed = speed;
        this.scale = scale;
        this.minionId = minionId;
        this.minionCap = minionCap;
        this.aoeRadius = aoeRadius;
        this.aoeDamage = aoeDamage;
        this.tint = tint;
    }

    public String id() {
        return id;
    }

    public String zh() {
        return zh;
    }

    public String en() {
        return en;
    }

    public double maxHealth() {
        return maxHealth;
    }

    public double attackDamage() {
        return attackDamage;
    }

    public double armor() {
        return armor;
    }

    public double speed() {
        return speed;
    }

    public float scale() {
        return scale;
    }

    public String minionId() {
        return minionId;
    }

    public int minionCap() {
        return minionCap;
    }

    public double aoeRadius() {
        return aoeRadius;
    }

    public float aoeDamage() {
        return aoeDamage;
    }

    public int tint() {
        return tint;
    }

    public ResourceLocation texture() {
        return ResourceLocation.fromNamespaceAndPath("sfbridge", "textures/entity/boss/" + id + ".png");
    }

    public static BossProfile byId(String id) {
        for (BossProfile p : values()) {
            if (p.id.equals(id)) {
                return p;
            }
        }
        return null;
    }
}
