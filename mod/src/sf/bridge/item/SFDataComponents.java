package sf.bridge.item;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.RegisterEvent;
import sf.bridge.SFBridge;

/**
 * 自定义数据组件注册（1.21.1 的 DataComponentType）。
 *
 * <p>只注册一个 {@code sfbridge:fragment_material}：所有小数材料
 * （碎块 / 黏合块 / 拆解料）都复用这一个组件，避免每加一种材料就多一个注册项。</p>
 */
public final class SFDataComponents {

    public static DataComponentType<FragmentMaterial> FRAGMENT_MATERIAL;

    private SFDataComponents() {
    }

    public static void register(RegisterEvent event) {
        event.register(Registries.DATA_COMPONENT_TYPE,
                ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, "fragment_material"), () -> {
                    FRAGMENT_MATERIAL = DataComponentType.<FragmentMaterial>builder()
                            .persistent(FragmentMaterial.CODEC)
                            .networkSynchronized(FragmentMaterial.STREAM_CODEC)
                            .build();
                    return FRAGMENT_MATERIAL;
                });
    }
}
