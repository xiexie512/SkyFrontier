package sf.bridge;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import terrablender.api.Regions;
import sf.bridge.aero.SFAeroBlocks;
import sf.bridge.block.SFBlockEntities;
import sf.bridge.block.SFBlocks;
import sf.bridge.client.SFRenderers;
import sf.bridge.entity.SFEntities;
import sf.bridge.item.SFDataComponents;
import sf.bridge.item.SFItems;
import sf.bridge.mining.MiningHandler;
import sf.bridge.quest.ArcheryEvents;
import sf.bridge.quest.CompanionBridge;
import sf.bridge.quest.QuestEvents;
import sf.bridge.quest.ReviveAltarEvents;
import sf.bridge.worldgen.SFBiomeRegion;
import sf.bridge.worldgen.SFFeatures;

/**
 * 苍穹边境：失落文明 —— 桥接模组。
 *
 * 职责：
 * 1. 把核心数据包（任务/配方/战利品/标签/结构/群系/地形掉落）内置进本模组 jar，
 *    随模组全局加载，不再依赖存档 datapacks 手动复制，新世界也生效。
 * 2. 注册自定义物品（草药 / 啤酒花）与任务进度事件监听（击杀 / 拾取计数）。
 * 3. 预留实体 / 特征 / 群系权重注入等后续扩展点。
 *
 * 设计约束：主类只使用 FML / 事件总线 / 注册表事件等稳定 API，
 * 不直接调用 Minecraft 内部易变命名的方法，降低离线打包的重映射风险。
 */
@Mod(SFBridge.MODID)
@EventBusSubscriber(modid = SFBridge.MODID, bus = EventBusSubscriber.Bus.MOD)
public class SFBridge {

    public static final String MODID = "sfbridge";
    public static final String NAME = "SkyFrontier Bridge";
    public static final String VERSION = "1.3.0";

    public SFBridge() {
        System.out.println("[SFBridge] 苍穹边境桥接模组加载中 · " + VERSION);
        // 游戏事件总线：击杀 / 拾取 / 射箭命中 等服务端进度监听
        NeoForge.EVENT_BUS.register(QuestEvents.class);
        NeoForge.EVENT_BUS.register(ArcheryEvents.class);
        NeoForge.EVENT_BUS.register(CompanionBridge.class);
        NeoForge.EVENT_BUS.register(ReviveAltarEvents.class);
        // 逐点挖掘 / 修正方块 / 小数材料掉落（11.9–11.11）
        NeoForge.EVENT_BUS.register(MiningHandler.class);
        // TerraBlender：把两个自定义群系低权重注入主世界
        Regions.register(ResourceLocation.fromNamespaceAndPath("sfbridge", "overworld"), new SFBiomeRegion());
    }

    /**
     * mod 总线注册表事件：自定义物品在此注册。
     */
    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        // 按注册表类型分派：RegisterEvent 对每个 registry 各派发一次，
        // 只在匹配类型时注册对应条目，避免同键被重复注册。
        ResourceKey<? extends Registry<?>> key = event.getRegistryKey();
        if (Registries.ITEM.equals(key)) {
            SFItems.registerItems(event);
            SFBlocks.registerItems(event);
            // 18.2 十把遗迹钥匙
            sf.bridge.ruin.SFBossKeys.registerKeys(event);
            if (aeroLoaded()) {
                SFAeroBlocks.registerItems(event);
            }
        } else if (Registries.BLOCK.equals(key)) {
            SFBlocks.registerBlocks(event);
            if (aeroLoaded()) {
                SFAeroBlocks.registerBlocks(event);
            }
        } else if (Registries.ENTITY_TYPE.equals(key)) {
            SFEntities.registerEntities(event);
            sf.bridge.entity.boss.SFBosses.registerEntities(event);
        } else if (Registries.FEATURE.equals(key)) {
            SFFeatures.registerFeatures(event);
        } else if (Registries.BLOCK_ENTITY_TYPE.equals(key)) {
            SFBlockEntities.register(event);
            if (aeroLoaded()) {
                SFAeroBlocks.registerBlockEntities(event);
            }
        } else if (Registries.DATA_COMPONENT_TYPE.equals(key)) {
            SFDataComponents.register(event);
        }
    }

    /** 航空学是否就位；未装时整条桨叶接入跳过，避免类加载失败。 */
    public static boolean aeroLoaded() {
        return ModList.get().isLoaded("aeronautics");
    }

    /** mod 总线事件：注册自定义实体属性。 */
    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        SFEntities.registerAttributes(event);
        sf.bridge.entity.boss.SFBosses.registerAttributes(event);
    }

    /** mod 总线事件：注册自定义实体地面生成放置规则。 */
    @SubscribeEvent
    public static void onPlacements(RegisterSpawnPlacementsEvent event) {
        SFEntities.registerPlacements(event);
        sf.bridge.entity.boss.SFBosses.registerPlacements(event);
    }

    /** mod 总线事件（客户端）：为自定义实体绑定渲染器。 */
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        SFRenderers.register(event);
    }

    /**
     * mod 总线事件：把自定义物品加入原版「物品原料」创造标签页。
     */
    @SubscribeEvent
    public static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (!"minecraft:ingredients".equals(event.getTabKey().location().toString())) {
            return;
        }
        CreativeModeTab.TabVisibility visibility = CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS;
        if (SFItems.HERB_ITEM != null) {
            event.accept(new ItemStack(SFItems.HERB_ITEM), visibility);
        }
        if (SFItems.HOP_ITEM != null) {
            event.accept(new ItemStack(SFItems.HOP_ITEM), visibility);
        }
        if (SFItems.STRONG_GLUE_ITEM != null) {
            event.accept(new ItemStack(SFItems.STRONG_GLUE_ITEM), visibility);
        }
        if (SFBlocks.RUIN_CORE_ITEM != null) {
            event.accept(new ItemStack(SFBlocks.RUIN_CORE_ITEM), visibility);
        }
        for (var key : sf.bridge.ruin.SFBossKeys.items()) {
            event.accept(new ItemStack(key), visibility);
        }
        if (SFBlocks.TARGET_ITEM != null) {
            event.accept(new ItemStack(SFBlocks.TARGET_ITEM), visibility);
        }
        if (SFBlocks.REVIVE_ALTAR_ITEM != null) {
            event.accept(new ItemStack(SFBlocks.REVIVE_ALTAR_ITEM), visibility);
        }
        if (SFBlocks.IRREGULAR_ROCK_ITEM != null) {
            event.accept(new ItemStack(SFBlocks.IRREGULAR_ROCK_ITEM), visibility);
        }
        if (SFItems.SURVEYOR_GOGGLES_ITEM != null) {
            event.accept(new ItemStack(SFItems.SURVEYOR_GOGGLES_ITEM), visibility);
        }
        if (SFBlocks.ENVELOPE_SKIN_ITEM != null) {
            event.accept(new ItemStack(SFBlocks.ENVELOPE_SKIN_ITEM), visibility);
        }
        if (SFItems.QUARRY_CHISEL_ITEM != null) {
            event.accept(new ItemStack(SFItems.QUARRY_CHISEL_ITEM), visibility);
        }
        if (SFBlocks.REINFORCED_ROCK_ITEM != null) {
            event.accept(new ItemStack(SFBlocks.REINFORCED_ROCK_ITEM), visibility);
        }
        if (aeroLoaded()) {
            for (sf.bridge.aero.PropellerTier tier : sf.bridge.aero.PropellerTier.values()) {
                if (SFAeroBlocks.item(tier) != null) {
                    event.accept(new ItemStack(SFAeroBlocks.item(tier)), visibility);
                }
            }
        }
    }
}
