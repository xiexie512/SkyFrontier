package sf.bridge.quest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 18.6 任务按「游戏日」轮换的参数表。
 *
 * <p>文件：{@code config/sfbridge/quest_day.json}，缺字段按默认值补齐，
 * 解析失败整份回退默认值（配置写错不能把任务系统带崩）。</p>
 *
 * <p>口径（对应提示词 18.6）：</p>
 * <ul>
 *   <li>{@code reroll-on-new-day}：新的一天开始时是否推动任务轮换；</li>
 *   <li>{@code side-delay-min-days} / {@code side-delay-max-days}：当日主线没做完时，
 *       支线轮换周期从 1 天开始逐日拉长，最长 10 天；</li>
 *   <li>{@code daily-objective}：用来判断「当日主线是否完成」的记分板 objective，
 *       每日任务完成时由 {@code justquests:command} 奖励 +1。</li>
 * </ul>
 */
public record QuestDayConfig(
        boolean enabled,
        boolean rerollOnNewDay,
        boolean announce,
        int sideDelayMinDays,
        int sideDelayMaxDays,
        String dailyObjective,
        int checkIntervalTicks) {

    private static volatile QuestDayConfig cached;

    public static QuestDayConfig defaults() {
        return new QuestDayConfig(true, true, true, 1, 10, "sf_daily_ok", 100);
    }

    public static QuestDayConfig get() {
        QuestDayConfig local = cached;
        if (local == null) {
            local = load();
            cached = local;
        }
        return local;
    }

    public static void invalidate() {
        cached = null;
    }

    private static QuestDayConfig load() {
        QuestDayConfig d = defaults();
        Path file = Path.of("config", "sfbridge", "quest_day.json");
        if (!Files.isRegularFile(file)) {
            return d;
        }
        try {
            JsonObject o = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            int min = integer(o, "side-delay-min-days", d.sideDelayMinDays());
            int max = integer(o, "side-delay-max-days", d.sideDelayMaxDays());
            if (min < 1) {
                min = 1;
            }
            if (max < min) {
                max = min;
            }
            if (max > 10) {
                max = 10;
            }
            return new QuestDayConfig(
                    bool(o, "enabled", d.enabled()),
                    bool(o, "reroll-on-new-day", d.rerollOnNewDay()),
                    bool(o, "announce", d.announce()),
                    min,
                    max,
                    string(o, "daily-objective", d.dailyObjective()),
                    Math.max(20, integer(o, "check-interval-ticks", d.checkIntervalTicks())));
        } catch (Exception e) {
            System.out.println("[SFBridge] quest_day.json 解析失败，回退默认值: " + e);
            return d;
        }
    }

    private static boolean has(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull();
    }

    private static boolean bool(JsonObject o, String key, boolean fallback) {
        return has(o, key) ? o.get(key).getAsBoolean() : fallback;
    }

    private static int integer(JsonObject o, String key, int fallback) {
        return has(o, key) ? o.get(key).getAsInt() : fallback;
    }

    private static String string(JsonObject o, String key, String fallback) {
        if (!has(o, key)) {
            return fallback;
        }
        String v = o.get(key).getAsString();
        return v.isBlank() ? fallback : v;
    }
}
