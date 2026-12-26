package sf.bridge.quest;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.Scoreboard;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import sf.bridge.SFBridge;

/**
 * 18.6 任务「按游戏日」轮换的驱动器。
 *
 * <p>游戏日 = 主世界 {@code dayTime / 24000}。每跨过一天执行一次结算：</p>
 * <ol>
 *   <li>读记分板 {@code sf_daily_ok} 的全服合计，与上次边界时的快照比较，
 *       判断「当日主线（每日任务）是否完成」；</li>
 *   <li>完成 → 连败清零、支线轮换周期回到下限（默认 1 天）；</li>
 *   <li>未完成 → 连败 +1，轮换周期按 1→10 天逐级拉长；</li>
 *   <li>到点则让 JustQuests 重掷一批日常委托（{@code GenV2.reroll()}），
 *       未到点则只广播「还差几天」。</li>
 * </ol>
 *
 * <p>为什么不用 JustQuests 自带的 {@code generatorCycleHours}：它是按现实小时轮换的，
 * 而提示词要求按游戏日（24000 tick）轮换，所以由本类接管节奏，
 * 只借用它的生成与发牌能力。JustQuests 未安装时整条链路自动跳过。</p>
 */
@EventBusSubscriber(modid = SFBridge.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class QuestDayDirector {

    private static final long TICKS_PER_DAY = 24000L;
    /** 记分板 objective 不存在时的哨兵值：这一天不做「完成/未完成」判定。 */
    private static final long UNKNOWN = Long.MIN_VALUE;

    private static int ticks;

    private QuestDayDirector() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        QuestDayConfig cfg = QuestDayConfig.get();
        if (!cfg.enabled()) {
            return;
        }
        if (++ticks < cfg.checkIntervalTicks()) {
            return;
        }
        ticks = 0;

        MinecraftServer server = event.getServer();
        ServerLevel overworld = server.overworld();
        if (overworld == null) {
            return;
        }
        long day = Math.floorDiv(overworld.getDayTime(), TICKS_PER_DAY);
        QuestDayData data = data(server);

        if (data.lastDay() < 0L) {
            // 第一次进入：只记基线，不结算，避免老存档一进来就把连败算上。
            data.lastDay(day);
            data.dailyScoreSnapshot(dailyScore(server, cfg));
            return;
        }
        if (day <= data.lastDay()) {
            return;
        }

        long previous = data.lastDay();
        data.lastDay(day);
        // 睡觉跳过夜晚、或长时间离线后一次跨很多天：最多补算 10 天，防止刷屏与异常值。
        long steps = Math.min(day - previous, 10L);
        for (long i = 0; i < steps; i++) {
            advanceOneDay(server, data, cfg, day - steps + i + 1);
        }
    }

    /** 跨过一天：判定主线 -> 调整周期 -> 到点则重掷。 */
    private static void advanceOneDay(MinecraftServer server, QuestDayData data, QuestDayConfig cfg, long dayIndex) {
        long total = dailyScore(server, cfg);
        boolean known = total != UNKNOWN;
        boolean dailyDone = known && total > data.dailyScoreSnapshot();
        if (known) {
            data.dailyScoreSnapshot(total);
        }

        data.daysPassed(data.daysPassed() + 1);
        data.daysSinceReroll(data.daysSinceReroll() + 1);

        if (!known) {
            // objective 缺失（老存档没跑 init_objectives）：保持原周期，照常轮换。
        } else if (dailyDone) {
            data.missedStreak(0);
            data.sideDelayDays(cfg.sideDelayMinDays());
        } else {
            data.missedStreak(data.missedStreak() + 1);
            int delay = cfg.sideDelayMinDays() + data.missedStreak() - 1;
            data.sideDelayDays(Math.min(cfg.sideDelayMaxDays(), delay));
        }

        boolean due = !known || dailyDone || data.daysSinceReroll() >= data.sideDelayDays();
        if (!cfg.rerollOnNewDay()) {
            if (cfg.announce()) {
                announce(server, "§7第 " + (data.daysPassed()) + " 日。轮换已关闭，委托保持不变。");
            }
            return;
        }
        if (!due) {
            if (cfg.announce()) {
                int left = data.sideDelayDays() - data.daysSinceReroll();
                announce(server, "§7第 " + data.daysPassed() + " 日。今日的活儿没做完，"
                        + "新的委托要再等 " + Math.max(1, left) + " 天。");
            }
            return;
        }

        int rolled = QuestGeneratorBridge.rerollQuietly();
        data.lastRerollOk(rolled >= 0);
        if (rolled >= 0) {
            data.daysSinceReroll(0);
        }
        if (cfg.announce()) {
            if (rolled > 0) {
                announce(server, "§e新的委托挂上了墙：共 " + rolled + " 件。");
            } else if (rolled == 0) {
                announce(server, "§7墙上的委托没有换。");
            } else {
                announce(server, "§7委托板今天没开（JustQuests 未就绪）。");
            }
        }
    }

    /** 全服 {@code sf_daily_ok} 合计；objective 不存在返回 {@link #UNKNOWN}。 */
    private static long dailyScore(MinecraftServer server, QuestDayConfig cfg) {
        Scoreboard board = server.getScoreboard();
        Objective objective = board.getObjective(cfg.dailyObjective());
        if (objective == null) {
            return UNKNOWN;
        }
        long total = 0L;
        for (PlayerScoreEntry entry : board.listPlayerScores(objective)) {
            total += entry.value();
        }
        return total;
    }

    static void announce(MinecraftServer server, String text) {
        server.getPlayerList().broadcastSystemMessage(Component.literal(text), false);
    }

    public static QuestDayData data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(QuestDayData.FACTORY, QuestDayData.FILE_ID);
    }

    /** 状态摘要，给 /sfday 用。 */
    public static String describe(MinecraftServer server) {
        QuestDayConfig cfg = QuestDayConfig.get();
        QuestDayData data = data(server);
        long day = Math.floorDiv(server.overworld().getDayTime(), TICKS_PER_DAY);
        long total = dailyScore(server, cfg);
        return "游戏日 " + day
                + "（已结算 " + data.daysPassed() + " 天）"
                + "，当日主线记分 " + (total == UNKNOWN ? "objective 缺失" : String.valueOf(total))
                + "，连败 " + data.missedStreak()
                + "，支线周期 " + data.sideDelayDays() + " 天"
                + "，距上次轮换 " + data.daysSinceReroll() + " 天"
                + "，上次轮换 " + (data.lastRerollOk() ? "成功" : "失败");
    }

    /** 供命令强制推进一天（测试用，不动游戏时间）。 */
    public static String forceAdvance(MinecraftServer server) {
        QuestDayData data = data(server);
        if (data.lastDay() < 0L) {
            data.lastDay(Math.floorDiv(server.overworld().getDayTime(), TICKS_PER_DAY));
        }
        advanceOneDay(server, data, QuestDayConfig.get(), data.lastDay());
        return describe(server);
    }
}
