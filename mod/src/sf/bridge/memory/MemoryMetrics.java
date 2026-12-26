package sf.bridge.memory;

/**
 * 19.2 指标采集结果。用装箱 Double 表示「这项拿不到」：
 * 鸿蒙 PC 拿不到系统内存压力、服务端拿不到 FPS 时传 null，
 * 评分会把该权重剔除后重新归一化，而不是用 0 压低分数。
 */
public record MemoryMetrics(
        Double heapUsage,
        Double memoryPressure,
        Double gcPauseRatio,
        Double swapGrowth,
        Double entityRatio,
        Double prefetchRatio,
        Double cacheHit,
        Double fpsRatio,
        boolean bossFight,
        boolean activeDialog) {

    public static MemoryMetrics ofHeap(double heapUsage) {
        return new MemoryMetrics(heapUsage, null, null, null, null, null, null, null, false, false);
    }
}
