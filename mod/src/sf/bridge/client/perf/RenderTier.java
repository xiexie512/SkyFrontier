package sf.bridge.client.perf;

/**
 * 11.14 三档画质档位：每档给出一组「安全上限」，自动调优只在上限内移动。
 *
 * <p>低画质走轻量路线（小视距、最少粒子、云关掉），中画质是默认推荐，
 * 高画质才开完整粒子与云。档位本身不替换渲染后端——自研后端还没接，
 * 这里负责的是「在同一套原版渲染下，把最贵的那几项压到该档该有的水平」。</p>
 */
public enum RenderTier {

    LOW("low", "低画质", 6, 6, 0.5f, "minimal", false, false),
    MEDIUM("medium", "中画质", 10, 8, 0.75f, "decreased", true, false),
    HIGH("high", "高画质", 16, 12, 1.0f, "all", true, true);

    private final String id;
    private final String zh;
    private final int renderDistance;
    private final int simulationDistance;
    private final float entityDistanceScale;
    private final String particles;
    private final boolean clouds;
    private final boolean fancyGraphics;

    RenderTier(String id, String zh, int renderDistance, int simulationDistance,
               float entityDistanceScale, String particles, boolean clouds, boolean fancyGraphics) {
        this.id = id;
        this.zh = zh;
        this.renderDistance = renderDistance;
        this.simulationDistance = simulationDistance;
        this.entityDistanceScale = entityDistanceScale;
        this.particles = particles;
        this.clouds = clouds;
        this.fancyGraphics = fancyGraphics;
    }

    public String id() {
        return id;
    }

    public String zh() {
        return zh;
    }

    public int renderDistance() {
        return renderDistance;
    }

    public int simulationDistance() {
        return simulationDistance;
    }

    public float entityDistanceScale() {
        return entityDistanceScale;
    }

    public String particles() {
        return particles;
    }

    public boolean clouds() {
        return clouds;
    }

    public boolean fancyGraphics() {
        return fancyGraphics;
    }

    public RenderTier up() {
        return this == LOW ? MEDIUM : HIGH;
    }

    public RenderTier down() {
        return this == HIGH ? MEDIUM : LOW;
    }

    public static RenderTier byName(String name) {
        for (RenderTier t : values()) {
            if (t.id.equalsIgnoreCase(name)) {
                return t;
            }
        }
        return MEDIUM;
    }
}
