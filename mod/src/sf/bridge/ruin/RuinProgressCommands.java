package sf.bridge.ruin;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import sf.bridge.SFBridge;

/**
 * {@code /sfprogress}：查看十位 Boss 的击败次数与门的状态，OP 可手工解锁（测试用）。
 */
@EventBusSubscriber(modid = SFBridge.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class RuinProgressCommands {

    private RuinProgressCommands() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("sfprogress")
                .requires(source -> source.hasPermission(2))
                .executes(ctx -> status(ctx.getSource()))
                .then(Commands.literal("unlock")
                        .then(Commands.argument("boss", StringArgumentType.string())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        SFBossKeys.DEFS.stream().map(SFBossKeys.KeyDef::bossId).toList(), builder))
                                .executes(ctx -> unlock(ctx)))));
    }

    private static int status(CommandSourceStack source) {
        SFProgress progress = RuinCoreEvents.progress(source.getLevel());
        StringBuilder sb = new StringBuilder("§e遗迹进度：");
        for (SFBossKeys.KeyDef def : SFBossKeys.DEFS) {
            int kills = progress.kills(def.bossId());
            boolean open = progress.portalUnlocked(RuinCoreEvents.portalId(def.bossId()));
            sb.append("\n§7· ").append(def.ruinZh()).append(" §f")
                    .append(kills == 0 ? "未击败" : "已击败 " + kills + " 次")
                    .append(" §8| §").append(open ? "a门已亮" : "8门未亮");
        }
        String text = sb.toString();
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int unlock(CommandContext<CommandSourceStack> ctx) {
        String boss = StringArgumentType.getString(ctx, "boss");
        SFProgress progress = RuinCoreEvents.progress(ctx.getSource().getLevel());
        boolean added = progress.unlockPortal(RuinCoreEvents.portalId(boss));
        ctx.getSource().sendSuccess(() -> Component.literal(
                added ? "§a已解锁：" + boss : "§7本来就已经解锁：" + boss), true);
        return 1;
    }
}
