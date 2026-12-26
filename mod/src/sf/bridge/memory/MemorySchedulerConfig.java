package sf.bridge.memory;

/** 19.8 配置键的 Java 默认值。 */
public record MemorySchedulerConfig(
        MemoryRamClass ramClass,
        int hotRadius,
        int fullActiveRadius,
        int warmMaxRings,
        int warmUpdateIntervalTicks,
        boolean prefetch,
        double lowRamElevated,
        double lowRamHigh,
        double lowRamCritical,
        double standardElevated,
        double standardHigh,
        double standardCritical,
        int downgradeHysteresis,
        double downgradeMargin,
        int sampleIntervalTicks,
        int resumeDelayTicks,
        double entityCap) {

    public static MemorySchedulerConfig defaults() {
        return new MemorySchedulerConfig(
                MemoryRamClass.STANDARD,
                4,   // 9×9 热区
                1,   // 核心 3×3
                2,   // 温区最多 2 圈
                20,
                true,
                0.35, 0.55, 0.75,
                0.40, 0.60, 0.80,
                3,
                0.05,
                20,
                40,
                1600.0);
    }

    public double[] thresholds(MemoryRamClass cls) {
        return cls == MemoryRamClass.LOW_RAM
                ? new double[] {lowRamElevated, lowRamHigh, lowRamCritical}
                : new double[] {standardElevated, standardHigh, standardCritical};
    }
}
