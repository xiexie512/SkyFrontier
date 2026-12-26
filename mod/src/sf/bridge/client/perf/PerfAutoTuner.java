package sf.bridge.client.perf;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.ParticleStatus;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import sf.bridge.SFBridge;

/**
 * 11.14 / 19 客户端侧的画质自动调优。
 *
 * <p>每 {@code sampleSeconds}（10–60 秒，默认 15）取一次当前 FPS：</p>
 * <ul>
 *   <li>连续 2 次低于 {@code targetFps - 10} → 降一档；</li>
 *   <li>连续 3 次高于 {@code targetFps + 5} 且距上次降档超过 60 秒 → 升一档；</li>
 *   <li>档位只在自己的上限内调（视距/模拟距离/粒子/云/实体距离），不碰光影包。</li>
 * </ul>
 *
 * <p>开关：{@code /sfperf off} 关掉自动调优（此后一切画质设置保持人手调的样子），
 * {@code /sfperf set low|medium|high} 锁档，{@code /sfperf auto} 交回自动。</p>
 */
@EventBusSubscriber(modid = SFBridge.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class PerfAutoTuner {

    private static RenderTierConfig config = RenderTierConfig.load();
    private static RenderTier tier = detect();

    private static int tickCounter;
    private static int lowStreak;
    private static int highStreak;
    private static long lastDowngradeTick;
    private static int lastFps;

    private PerfAutoTuner() {
    }

    /** 首次启动时按硬件猜一个起点：内存小的机器先给低档，其余给中档。 */
    private static RenderTier detect() {
        long maxMb = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        if (maxMb < 3000) {
            return RenderTier.LOW;
        }
        return RenderTier.MEDIUM;
    }

    public static RenderTier tier() {
        return tier;
    }

    public static RenderTierConfig config() {
        return config;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        int interval = Math.max(10, Math.min(60, config.sampleSeconds)) * 20;
        if (++tickCounter % interval != 0) {
            return;
        }
        if (!config.autoTune || !"auto".equalsIgnoreCase(config.mode)) {
            return;
        }
        lastFps = mc.getFps();
        int target = config.targetFps;
        if (lastFps < target - 10) {
            lowStreak++;
            highStreak = 0;
        } else if (lastFps > target + 5) {
            highStreak++;
            lowStreak = 0;
        } else {
            lowStreak = 0;
            highStreak = 0;
        }

        if (lowStreak >= 2 && tier != RenderTier.LOW) {
            switchTo(tier.down(), mc);
            lastDowngradeTick = mc.level.getGameTime();
            lowStreak = 0;
        } else if (highStreak >= 3 && tier != RenderTier.HIGH) {
            long since = mc.level.getGameTime() - lastDowngradeTick;
            if (since > 60 * 20L) {
                switchTo(tier.up(), mc);
                highStreak = 0;
            }
        }
    }

    /** 把档位落到实际选项上。 */
    public static void switchTo(RenderTier next, Minecraft mc) {
        tier = next;
        int rd = Math.min(next.renderDistance(), Math.max(2, config.maxRenderDistance));
        mc.options.renderDistance().set(rd);
        mc.options.simulationDistance().set(Math.min(next.simulationDistance(), rd));
        mc.options.entityDistanceScaling().set((double) next.entityDistanceScale());
        mc.options.particles().set(switch (next.particles()) {
            case "minimal" -> ParticleStatus.MINIMAL;
            case "decreased" -> ParticleStatus.DECREASED;
            default -> ParticleStatus.ALL;
        });
        mc.options.cloudStatus().set(next.clouds() ? CloudStatus.FANCY : CloudStatus.OFF);
        mc.options.graphicsMode().set(next.fancyGraphics() ? GraphicsStatus.FANCY : GraphicsStatus.FAST);
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal(
                    "画质档 → " + next.zh() + "（视距 " + rd + "）"), true);
        }
    }

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("sfperf")
                .executes(ctx -> {
                    Minecraft mc = Minecraft.getInstance();
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "§e画质：§f" + tier.zh()
                                    + "§7 自动调优：§f" + (config.autoTune ? "开" : "关")
                                    + "§7 模式：§f" + config.mode
                                    + "§7 上次采样 FPS：§f" + (lastFps == 0 ? "—" : lastFps)
                                    + "§7 采样间隔：§f" + config.sampleSeconds + "s"), false);
                    return 1;
                })
                .then(Commands.literal("off").executes(ctx -> {
                    config.autoTune = false;
                    config.save();
                    ctx.getSource().sendSuccess(() -> Component.literal("§7自动调优已关闭，画质不再自动变化。"), false);
                    return 1;
                }))
                .then(Commands.literal("auto").executes(ctx -> {
                    config.autoTune = true;
                    config.mode = "auto";
                    config.save();
                    ctx.getSource().sendSuccess(() -> Component.literal("§a自动调优已开启。"), false);
                    return 1;
                }))
                .then(Commands.literal("set")
                        .then(Commands.argument("tier", StringArgumentType.word())
                                .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        new String[]{"low", "medium", "high"}, b))
                                .executes(ctx -> {
                                    String name = StringArgumentType.getString(ctx, "tier");
                                    RenderTier next = RenderTier.byName(name);
                                    config.mode = next.id();
                                    config.autoTune = false;
                                    config.save();
                                    switchTo(next, Minecraft.getInstance());
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "§a已锁定档位：" + next.zh()), false);
                                    return 1;
                                })))
                .then(Commands.literal("interval")
                        .then(Commands.argument("seconds", com.mojang.brigadier.arguments.IntegerArgumentType.integer(10, 60))
                                .executes(ctx -> {
                                    int s = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "seconds");
                                    config.sampleSeconds = s;
                                    config.save();
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "§a采样间隔：" + s + " 秒"), false);
                                    return 1;
                                }))));
    }
}
