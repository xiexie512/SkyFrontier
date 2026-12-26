package sf.bridge.entity.boss;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import sf.bridge.SFBridge;

import java.util.EnumMap;
import java.util.Map;

/**
 * 18.3 九位守护者实体的注册中心（第十位「遗迹守卫」仍是 {@code ruin_guardian}，单独注册）。
 *
 * <p>每位守护者一个独立实体 id，属性来自 {@link BossProfile}；不参与自然刷怪，
 * 只由遗迹深处的钥匙上交逻辑召唤（18.2）。</p>
 */
public final class SFBosses {

    public static final Map<BossProfile, EntityType<SfBossEntity>> TYPES =
            new EnumMap<>(BossProfile.class);
    public static final Map<EntityType<?>, BossProfile> LOOKUP = new java.util.HashMap<>();

    private SFBosses() {
    }

    public static BossProfile profileOf(EntityType<?> type) {
        return LOOKUP.get(type);
    }

    public static void registerEntities(RegisterEvent event) {
        for (BossProfile profile : BossProfile.values()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, profile.id());
            event.register(Registries.ENTITY_TYPE, id, () -> {
                EntityType<SfBossEntity> type = EntityType.Builder
                        .of(SfBossEntity::new, MobCategory.MONSTER)
                        .sized(1.4F * profile.scale(), 2.6F * profile.scale())
                        .build(profile.id());
                TYPES.put(profile, type);
                LOOKUP.put(type, profile);
                return type;
            });
        }
    }

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        for (BossProfile profile : BossProfile.values()) {
            EntityType<SfBossEntity> type = TYPES.get(profile);
            if (type == null) {
                continue;
            }
            AttributeSupplier.Builder builder = new AttributeSupplier.Builder()
                    .add(Attributes.MAX_HEALTH, profile.maxHealth())
                    .add(Attributes.ATTACK_DAMAGE, profile.attackDamage())
                    .add(Attributes.ARMOR, profile.armor())
                    .add(Attributes.MOVEMENT_SPEED, profile.speed())
                    .add(Attributes.FOLLOW_RANGE, 24.0D)
                    .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D);
            event.put(type, builder.build());
        }
    }

    public static void registerPlacements(RegisterSpawnPlacementsEvent event) {
        for (BossProfile profile : BossProfile.values()) {
            EntityType<SfBossEntity> type = TYPES.get(profile);
            if (type == null) {
                continue;
            }
            event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.WORLD_SURFACE,
                    (t, level, spawnType, pos, random) -> false,
                    RegisterSpawnPlacementsEvent.Operation.AND);
        }
    }
}
