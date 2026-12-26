package sf.bridge.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import sf.bridge.SFBridge;

/**
 * 客户端初始化：注册键位与玩家动画层。
 *
 * <p>只挂在客户端（{@link Dist#CLIENT}），专用服务器不会加载这些类。</p>
 */
@EventBusSubscriber(modid = SFBridge.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SfClientSetup {

    private SfClientSetup() {
    }

    /** 键位注册。 */
    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(SfKeyBindings.DODGE);
    }

    /** 客户端 setup：挂玩家动画层工厂。 */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(SfPlayerAnimator::init);
    }
}
