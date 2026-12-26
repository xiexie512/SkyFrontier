package sf.bridge.worldgen;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.registries.RegisterEvent;
import sf.bridge.SFBridge;

/**
 * 自定义世界生成 Feature 注册。
 *
 *  - sfbridge:road            代码生成野外土路（见 {@link SFRoadFeature}）
 *  - sfbridge:caravan_station 商队驿站（见 {@link SFCaravanStationFeature}）
 *  - sfbridge:wood_bridge     木桥（见 {@link SFWoodBridgeFeature}）
 *  - sfbridge:water_channel   水渠（见 {@link SFWaterChannelFeature}）
 *
 * 数据包侧需配套 configured_feature / placed_feature，并在群系 features 列表引用。
 */
public final class SFFeatures {

    public static final ResourceLocation ROAD = id("road");
    public static final ResourceLocation CARAVAN_STATION = id("caravan_station");
    public static final ResourceLocation WOOD_BRIDGE = id("wood_bridge");
    public static final ResourceLocation WATER_CHANNEL = id("water_channel");
    /** 11.9 地形自然不规则方块（代码侧坡度/噪声判定）。 */
    public static final ResourceLocation TERRAIN_IRREGULAR = id("terrain_irregular");

    public static Feature<NoneFeatureConfiguration> ROAD_FEATURE;
    public static Feature<NoneFeatureConfiguration> CARAVAN_FEATURE;
    public static Feature<NoneFeatureConfiguration> BRIDGE_FEATURE;
    public static Feature<NoneFeatureConfiguration> CHANNEL_FEATURE;
    public static Feature<NoneFeatureConfiguration> TERRAIN_IRREGULAR_FEATURE;

    private SFFeatures() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, path);
    }

    public static void registerFeatures(RegisterEvent event) {
        event.register(Registries.FEATURE, ROAD, () -> {
            ROAD_FEATURE = new SFRoadFeature();
            return ROAD_FEATURE;
        });
        event.register(Registries.FEATURE, CARAVAN_STATION, () -> {
            CARAVAN_FEATURE = new SFCaravanStationFeature();
            return CARAVAN_FEATURE;
        });
        event.register(Registries.FEATURE, WOOD_BRIDGE, () -> {
            BRIDGE_FEATURE = new SFWoodBridgeFeature();
            return BRIDGE_FEATURE;
        });
        event.register(Registries.FEATURE, WATER_CHANNEL, () -> {
            CHANNEL_FEATURE = new SFWaterChannelFeature();
            return CHANNEL_FEATURE;
        });
        event.register(Registries.FEATURE, TERRAIN_IRREGULAR, () -> {
            TERRAIN_IRREGULAR_FEATURE = new SFTerrainIrregularFeature();
            return TERRAIN_IRREGULAR_FEATURE;
        });
    }
}
