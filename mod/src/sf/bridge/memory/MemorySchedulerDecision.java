package sf.bridge.memory;

import java.util.List;
import java.util.Set;

/** 一次采样的调度结论。 */
public record MemorySchedulerDecision(
        MemoryTier tier,
        MemoryTier previousTier,
        double score,
        MemoryRamClass ramClass,
        boolean bossFight,
        Set<MemoryAction> actions,
        List<String> reasons) {

    public boolean changed() {
        return tier != previousTier;
    }
}
