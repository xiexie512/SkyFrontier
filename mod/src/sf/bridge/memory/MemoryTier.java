package sf.bridge.memory;

/** 19.3 压力档位，序号越大越紧张。 */
public enum MemoryTier {
    STABLE,
    ELEVATED,
    HIGH,
    CRITICAL;

    public boolean isAtLeast(MemoryTier other) {
        return this.ordinal() >= other.ordinal();
    }
}
