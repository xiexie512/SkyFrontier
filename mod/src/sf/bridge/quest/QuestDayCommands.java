package sf.bridge.quest;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import sf.bridge.SFBridge;

/**
 * {@code /sfday} 命令族：查看任务日轮状态、强制推进一天、手动重掷、热重载配置。
 *
 * <p>需要 OP（权限等级 2）。</p>
 */
@EventBusSubscriber(modid = SFBridge.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class QuestDayCommands {

    private QuestDayCommands() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("sfday")
                .requires(source -> source.hasPermission(2))
                .executes(ctx -> status(ctx.getSource()))
                .then(Commands.literal("status")
                        .executes(ctx -> status(ctx.getSource())))
                .then(Commands.literal("now")
                        .executes(ctx -> {
                            CommandSourceStack src = ctx.getSource();
                            String text = QuestDayDirector.forceAdvance(src.getServer());
                            src.sendSuccess(() -> Component.literal("§a强制推进一天：" + text), false);
                            return 1;
                        }))
                .then(Commands.literal("reroll")
                        .executes(ctx -> {
                            CommandSourceStack src = ctx.getSource();
                            int n = QuestGeneratorBridge.rerollQuietly();
                            QuestDayDirector.data(src.getServer()).lastRerollOk(n >= 0);
                            if (n >= 0) {
                                QuestDayDirector.data(src.getServer()).daysSinceReroll(0);
                            }
                            String msg = n > 0 ? "§a已重掷，挂出 " + n + " 件委托。"
                                    : n == 0 ? "§7生成器认为无需重掷。"
                                    : "§cJustQuests 生成器不可用。";
                            src.sendSuccess(() -> Component.literal(msg), true);
                            return n >= 0 ? 1 : 0;
                        }))
                .then(Commands.literal("reload")
                        .executes(ctx -> {
                            CommandSourceStack src = ctx.getSource();
                            QuestDayConfig.invalidate();
                            QuestDayConfig cfg = QuestDayConfig.get();
                            String text = "enabled=" + cfg.enabled()
                                    + " rerollOnNewDay=" + cfg.rerollOnNewDay()
                                    + " sideDelay=" + cfg.sideDelayMinDays() + ".." + cfg.sideDelayMaxDays() + "天"
                                    + " objective=" + cfg.dailyObjective();
                            src.sendSuccess(() -> Component.literal("§a已重载 quest_day.json：" + text), false);
                            return 1;
                        })));
    }

    private static int status(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        String text = QuestDayDirector.describe(server);
        source.sendSuccess(() -> Component.literal("§e任务日轮：" + text), false);
        return 1;
    }
}
