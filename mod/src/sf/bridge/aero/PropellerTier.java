package sf.bridge.aero;

/**
 * 三档自制桨叶参数（提示词 11.6.1）。
 *
 * <p>数值口径：轻型追求转速与低阻力，重型追求推力但吃转速。
 * 与航空学自带的木质 / 安山岩桨叶同量级，方便混装。</p>
 */
public enum PropellerTier {

    /** 轻型：小半径、低推力、低气流扰动。 */
    LIGHT("light_propeller", 4.5, 6.0, 1.2f, 0.1875f),
    /** 中型：与木质桨叶同档，适合常规飞行器。 */
    MEDIUM("medium_propeller", 7.5, 9.0, 1.5f, 0.1875f),
    /** 重型：大半径、高推力，需要更高转速才有效。 */
    HEAVY("heavy_propeller", 11.0, 12.0, 1.9f, 0.1875f);

    private final String blockId;
    private final double thrust;
    private final double airflow;
    private final float radius;
    private final float offset;

    PropellerTier(String blockId, double thrust, double airflow, float radius, float offset) {
        this.blockId = blockId;
        this.thrust = thrust;
        this.airflow = airflow;
        this.radius = radius;
        this.offset = offset;
    }

    public String blockId() {
        return blockId;
    }

    /** 满转速下的推力系数。 */
    public double thrust() {
        return thrust;
    }

    /** 气流影响半径系数。 */
    public double airflow() {
        return airflow;
    }

    /** 桨叶半径（格）。 */
    public float radius() {
        return radius;
    }

    /** 桨叶相对轴承的偏置。 */
    public float offset() {
        return offset;
    }
}
