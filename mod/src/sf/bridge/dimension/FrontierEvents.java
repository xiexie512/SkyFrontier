package sf.bridge.dimension;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import sf.bridge.SFBridge;

/**
 * 门后世界的每 tick 维护与调试命令。
 *
 * <ul>
 *   <li>每 100 tick 检查一次游戏日，跨日就给在门后世界的玩家刷新资源点（18.5）；</li>
 *   <li>{@code /sfdim}：看门后世界状态（当前第几天、已放资源点、已开启数量）；</li>
 *   <li>{@code /sfdim go &lt;0-9&gt;}：直接去第 N 个群系（会顺手解锁对应的门，测试用）；</li>
 *   <li>{@code /sfdim back}：回主世界。</li>
 * </ul>
 */
@EventBusSubscriber(modid = SFBridge.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class FrontierEvents {

    private static final int CHECK_INTERVAL = 100;
    private static int counter;

    private FrontierEvents() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (++counter % CHECK_INTERVAL != 0) {
            return;
        }
        ServerLevel frontier = event.getServer().getLevel(SFDimensions.FRONTIER);
        if (frontier == null) {
            return;
        }
        long day = frontier.getDayTime() / 24000L;
        ResourceNodes.tick(frontier, day);
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("sfdim")
                .requires(source -> source.hasPermission(2))
                .executes(ctx -> status(ctx.getSource()))
                .then(Commands.literal("go")
                        .then(Commands.argument("index", IntegerArgumentType.integer(0, 9))
                                .executes(ctx -> go(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "index")))))
                .then(Commands.literal("back").executes(ctx -> back(ctx.getSource()))));
    }

    private static int status(CommandSourceStack source) {
        ServerLevel frontier = source.getServer().getLevel(SFDimensions.FRONTIER);
        if (frontier == null) {
            source.sendFailure(Component.literal("门后世界没有加载：检查数据包 sf:skyfrontier 是否被识别。"));
            return 0;
        }
        ResourceNodes.Data data = ResourceNodes.data(frontier);
        long day = frontier.getDayTime() / 24000L;
        StringBuilder sb = new StringBuilder("§e门后世界：");
        sb.append("\n§7当前游戏日：§f").append(day).append(" §8（上次刷资源点：").append(data.lastDay()).append("）");
        sb.append("\n§7已放资源点：§f").append(data.placedCount()).append(" §7已开启：§f").append(data.openCount());
        sb.append("\n§7十座门：");
        for (int i = 0; i < SFDimensions.PORTAL_NAMES.length; i++) {
            boolean open = false;
            ServerPlayer any = source.getServer().getPlayerList().getPlayers().isEmpty()
                    ? null : source.getServer().getPlayerList().getPlayers().get(0);
            if (any != null) {
                open = PortalTravel.unlocked(any, i);
            }
            sb.append("\n§8· §f").append(i).append(" §7").append(SFDimensions.PORTAL_NAMES[i])
                    .append(" §8[").append(open ? "§a亮" : "§8暗").append("§8]");
        }
        String text = sb.toString();
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int go(CommandSourceStack source, int index) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("这个命令需要玩家执行。"));
            return 0;
        }
        PortalTravel.forceEnter(player, index);
        return 1;
    }

    private static int back(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("这个命令需要玩家执行。"));
            return 0;
        }
        PortalTravel.leave(player);
        return 1;
    }
}
