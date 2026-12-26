package sf.bridge.worldgen;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate.ParameterPoint;
import terrablender.api.Region;
import terrablender.api.RegionType;

import java.util.function.Consumer;

/**
 * 把数据包里的两个自定义群系低权重注入主世界（TerraBlender）。
 *
 * 纯数据包无法向主世界噪声参数表插入自定义群系；这里通过 TerraBlender 的 Region API，
 * 用 {@link #addBiomeSimilar} 把我方群系挂到相似原版群系的参数点上，
 * 权重取低值（2），只在相似气候带零星出现，不挤占原版群系分布。
 *
 * 群系 JSON 位于 data/sf/worldgen/biome/，随数据包注册到 Biome 注册表；
 * 本类仅负责在主世界噪声采样中为其分配参数点。
 */
public class SFBiomeRegion extends Region {

    public static final ResourceKey<Biome> AMBER_FOREST =
            ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("sf", "sf_amber_forest"));

    public static final ResourceKey<Biome> ANCIENT_RUINS =
            ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("sf", "sf_ancient_ruins"));

    /** 参照群系：琥珀森林近似温带森林；遗迹群系近似平原。 */
    private static final ResourceKey<Biome> REF_FOREST =
            ResourceKey.create(Registries.BIOME, ResourceLocation.parse("minecraft:forest"));
    private static final ResourceKey<Biome> REF_PLAINS =
            ResourceKey.create(Registries.BIOME, ResourceLocation.parse("minecraft:plains"));

    public SFBiomeRegion() {
        super(ResourceLocation.fromNamespaceAndPath("sfbridge", "overworld"), RegionType.OVERWORLD, 2);
    }

    @Override
    public void addBiomes(Registry<Biome> registry,
                          Consumer<Pair<ParameterPoint, ResourceKey<Biome>>> consumer) {
        // 我方群系不存在于注册表时（例如数据包未加载）静默跳过，避免启动阶段 NPE。
        if (registry.get(AMBER_FOREST) != null) {
            addBiomeSimilar(consumer, REF_FOREST, AMBER_FOREST);
        }
        if (registry.get(ANCIENT_RUINS) != null) {
            addBiomeSimilar(consumer, REF_PLAINS, ANCIENT_RUINS);
        }
    }
}
