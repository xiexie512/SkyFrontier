package sf.bridge.ruin;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 遗迹进度：每位 Boss 被击败过几次、哪些门已解锁。
 *
 * <p>存主世界 {@code data/sfbridge_progress.dat}。只记计数与开关，
 * 掉落/宝箱内容仍由战利品表与 {@link RuinCoreEvents} 现算。</p>
 *
 * <p>为什么记次数：18.2 要求「第一次奖励更多、再次上交可复活、第二次奖励降低」，
 * 判定依据就是这里的第一/第二次。</p>
 */
public final class SFProgress extends SavedData {

    public static final String FILE_ID = "sfbridge_progress";
    public static final SavedData.Factory<SFProgress> FACTORY =
            new SavedData.Factory<>(SFProgress::new, SFProgress::load, DataFixTypes.LEVEL);

    private final Map<String, Integer> kills = new LinkedHashMap<>();
    private final Set<String> portals = new LinkedHashSet<>();

    public SFProgress() {
    }

    public static SFProgress load(CompoundTag tag, HolderLookup.Provider registries) {
        SFProgress data = new SFProgress();
        ListTag killList = tag.getList("Kills", Tag.TAG_COMPOUND);
        for (int i = 0; i < killList.size(); i++) {
            CompoundTag entry = killList.getCompound(i);
            data.kills.put(entry.getString("Id"), entry.getInt("Count"));
        }
        ListTag portalList = tag.getList("Portals", Tag.TAG_STRING);
        for (int i = 0; i < portalList.size(); i++) {
            data.portals.add(portalList.getString(i));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag killList = new ListTag();
        kills.forEach((id, count) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Id", id);
            entry.putInt("Count", count);
            killList.add(entry);
        });
        tag.put("Kills", killList);
        ListTag portalList = new ListTag();
        portals.forEach(id -> portalList.add(net.minecraft.nbt.StringTag.valueOf(id)));
        tag.put("Portals", portalList);
        return tag;
    }

    public int kills(String bossId) {
        return kills.getOrDefault(bossId, 0);
    }

    public boolean everDefeated(String bossId) {
        return kills(bossId) > 0;
    }

    /** 记一次击败，返回这是第几次（1 = 首杀）。 */
    public int recordKill(String bossId) {
        int next = kills(bossId) + 1;
        kills.put(bossId, next);
        setDirty();
        return next;
    }

    public boolean portalUnlocked(String portalId) {
        return portals.contains(portalId);
    }

    public boolean unlockPortal(String portalId) {
        if (portals.add(portalId)) {
            setDirty();
            return true;
        }
        return false;
    }

    public Set<String> portals() {
        return Set.copyOf(portals);
    }
}
