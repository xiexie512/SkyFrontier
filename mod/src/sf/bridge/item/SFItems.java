package sf.bridge.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.RegisterEvent;
import sf.bridge.SFBridge;

/**
 * 苍穹边境自定义物品注册。
 *
 * 本轮落地：
 *  - sfbridge:sf_herb  草药（对应支线 side.034 采集草药）
 *  - sfbridge:sf_hop   啤酒花（对应支线 side.032 采集啤酒花）
 *
 * 物品模型 / 贴图 / 语言条目由资源包 assets/sfbridge 提供；
 * 此处只负责注册表项、基础堆叠上限与实例持有。
 */
public final class SFItems {

    public static final ResourceLocation HERB = id("sf_herb");
    public static final ResourceLocation HOP = id("sf_hop");
    public static final ResourceLocation QUARRY_CHISEL = id("quarry_chisel");
    /** 11.12 强力胶：黏合材料之一，硬度保留最高。 */
    public static final ResourceLocation STRONG_GLUE = id("strong_glue");
    /** 11.6 A4 护目镜：右键方块读结构数据（硬度/破损/材料/质量）。 */
    public static final ResourceLocation SURVEYOR_GOGGLES = id("surveyor_goggles");

    public static Item HERB_ITEM;
    public static Item HOP_ITEM;
    public static Item QUARRY_CHISEL_ITEM;
    public static Item STRONG_GLUE_ITEM;
    public static Item SURVEYOR_GOGGLES_ITEM;

    private SFItems() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, path);
    }

    /** 挂在 mod 总线 RegisterEvent 的 ITEM 派发上调用。 */
    public static void registerItems(RegisterEvent event) {
        event.register(Registries.ITEM, HERB, () -> {
            HERB_ITEM = new Item(new Item.Properties().stacksTo(64));
            return HERB_ITEM;
        });
        event.register(Registries.ITEM, HOP, () -> {
            HOP_ITEM = new Item(new Item.Properties().stacksTo(64));
            return HOP_ITEM;
        });
        // 强化凿子：加速挖掘的特殊工具（11.11）
        event.register(Registries.ITEM, QUARRY_CHISEL, () -> {
            QUARRY_CHISEL_ITEM = new QuarryChiselItem(new Item.Properties().durability(720));
            return QUARRY_CHISEL_ITEM;
        });
        // 巡测护目镜：右键方块报硬度/破损等级/剩余材料/质量估算（11.6 A4 自包含替代）
        event.register(Registries.ITEM, SURVEYOR_GOGGLES, () -> {
            SURVEYOR_GOGGLES_ITEM = new SurveyorGogglesItem(new Item.Properties().durability(256));
            return SURVEYOR_GOGGLES_ITEM;
        });
        // 强力胶：右键合并背包里的碎块（11.12）
        event.register(Registries.ITEM, STRONG_GLUE, () -> {
            STRONG_GLUE_ITEM = new Item(new Item.Properties().stacksTo(16));
            return STRONG_GLUE_ITEM;
        });
    }
}
