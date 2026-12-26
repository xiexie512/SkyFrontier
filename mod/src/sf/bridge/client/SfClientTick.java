package sf.bridge.client;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import sf.bridge.SFBridge;

/**
 * 客户端每 tick 驱动：闪避与玩家动作层。
 */
@EventBusSubscriber(modid = SFBridge.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public final class SfClientTick {

    private SfClientTick() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().level == null) {
            return;
        }
        SfDodge.tick();
        SfPlayerAnimator.tick();
    }

    /** 换世界时清掉动作缓存，避免沿用上一局的片段状态。 */
    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            SfPlayerAnimator.clear();
        }
    }
}
