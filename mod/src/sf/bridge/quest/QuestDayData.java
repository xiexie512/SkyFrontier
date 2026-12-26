package sf.bridge.quest;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * 任务日轮的持久化状态（存在主世界 {@code data/sfbridge_quest_days.dat}）。
 *
 * <p>只存判断轮换所需的计数，不存任务内容：任务内容全部由 JustQuests 生成/数据包提供。</p>
 */
public final class QuestDayData extends SavedData {

    public static final String FILE_ID = "sfbridge_quest_days";
    public static final SavedData.Factory<QuestDayData> FACTORY =
            new SavedData.Factory<>(QuestDayData::new, QuestDayData::load, DataFixTypes.LEVEL);

    /** 上次记录的游戏日（dayTime / 24000），-1 表示还没初始化过。 */
    private long lastDay = -1L;
    /** 已跨过多少个游戏日（从首次进入世界算起）。 */
    private long daysPassed;
    /** 上次跨界时 {@code sf_daily_ok} 的全服合计值，用来判断当日主线是否完成。 */
    private long dailyScoreSnapshot;
    /** 连续多少天没完成当日主线。 */
    private int missedStreak;
    /** 当前支线轮换周期（天），1..10。 */
    private int sideDelayDays = 1;
    /** 距上次轮换过了多少天。 */
    private int daysSinceReroll;
    /** 上次轮换是否真的执行成功（用于命令展示）。 */
    private boolean lastRerollOk = true;

    public QuestDayData() {
    }

    public static QuestDayData load(CompoundTag tag, HolderLookup.Provider registries) {
        QuestDayData d = new QuestDayData();
        d.lastDay = tag.contains("LastDay") ? tag.getLong("LastDay") : -1L;
        d.daysPassed = tag.getLong("DaysPassed");
        d.dailyScoreSnapshot = tag.getLong("DailySnapshot");
        d.missedStreak = tag.getInt("MissedStreak");
        d.sideDelayDays = tag.contains("SideDelayDays") ? Math.max(1, tag.getInt("SideDelayDays")) : 1;
        d.daysSinceReroll = tag.getInt("DaysSinceReroll");
        d.lastRerollOk = !tag.contains("LastRerollOk") || tag.getBoolean("LastRerollOk");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("LastDay", lastDay);
        tag.putLong("DaysPassed", daysPassed);
        tag.putLong("DailySnapshot", dailyScoreSnapshot);
        tag.putInt("MissedStreak", missedStreak);
        tag.putInt("SideDelayDays", sideDelayDays);
        tag.putInt("DaysSinceReroll", daysSinceReroll);
        tag.putBoolean("LastRerollOk", lastRerollOk);
        return tag;
    }

    public long lastDay() {
        return lastDay;
    }

    public void lastDay(long value) {
        lastDay = value;
        setDirty();
    }

    public long daysPassed() {
        return daysPassed;
    }

    public void daysPassed(long value) {
        daysPassed = value;
        setDirty();
    }

    public long dailyScoreSnapshot() {
        return dailyScoreSnapshot;
    }

    public void dailyScoreSnapshot(long value) {
        dailyScoreSnapshot = value;
        setDirty();
    }

    public int missedStreak() {
        return missedStreak;
    }

    public void missedStreak(int value) {
        missedStreak = Math.max(0, value);
        setDirty();
    }

    public int sideDelayDays() {
        return sideDelayDays;
    }

    public void sideDelayDays(int value) {
        sideDelayDays = Math.max(1, Math.min(10, value));
        setDirty();
    }

    public int daysSinceReroll() {
        return daysSinceReroll;
    }

    public void daysSinceReroll(int value) {
        daysSinceReroll = Math.max(0, value);
        setDirty();
    }

    public boolean lastRerollOk() {
        return lastRerollOk;
    }

    public void lastRerollOk(boolean value) {
        lastRerollOk = value;
        setDirty();
    }
}
