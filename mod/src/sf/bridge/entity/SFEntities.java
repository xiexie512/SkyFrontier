package sf.bridge.entity;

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

/**
 * 自定义实体注册中心。
 *
 * 本轮落地两个独立实体：
 *  - sfbridge:bandit  盗匪（MONSTER，近战攻击玩家）
 *  - sfbridge:child   孩子（CREATURE，被动游荡）
 *
 * 山羊、蝙蝠按既定口径复用原版生物，不在此注册。
 *
 * 注册链路：
 *  1. {@link RegisterEvent} 注册 ENTITY_TYPE；
 *  2. {@link EntityAttributeCreationEvent} 注册属性；
 *  3. {@link RegisterSpawnPlacementsEvent} 注册地面生成放置规则。
 */
public final class SFEntities {

    public static final ResourceLocation BANDIT = id("bandit");
    public static final ResourceLocation CHILD = id("child");
    public static final ResourceLocation GUARDIAN = id("ruin_guardian");

    public static EntityType<BanditEntity> BANDIT_TYPE;
    public static EntityType<ChildEntity> CHILD_TYPE;
    public static EntityType<RuinGuardianEntity> GUARDIAN_TYPE;

    private SFEntities() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, path);
    }

    /** mod 总线 RegisterEvent 的 ENTITY_TYPE 派发：注册实体类型。 */
    public static void registerEntities(RegisterEvent event) {
        event.register(Registries.ENTITY_TYPE, BANDIT, () -> {
            BANDIT_TYPE = EntityType.Builder.of(BanditEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .build("bandit");
            return BANDIT_TYPE;
        });
        event.register(Registries.ENTITY_TYPE, CHILD, () -> {
            CHILD_TYPE = EntityType.Builder.of(ChildEntity::new, MobCategory.CREATURE)
                    .sized(0.45F, 1.1F)
                    .build("child");
            return CHILD_TYPE;
        });
        event.register(Registries.ENTITY_TYPE, GUARDIAN, () -> {
            GUARDIAN_TYPE = EntityType.Builder.of(RuinGuardianEntity::new, MobCategory.MONSTER)
                    .sized(1.4F, 2.6F)
                    .build("ruin_guardian");
            return GUARDIAN_TYPE;
        });
    }

    /** mod 总线事件：注册实体属性。 */
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(BANDIT_TYPE, banditAttributes().build());
        event.put(CHILD_TYPE, childAttributes().build());
        event.put(GUARDIAN_TYPE, guardianAttributes().build());
    }

    /** mod 总线事件：注册地面生成放置规则。 */
    public static void registerPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(BANDIT_TYPE, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.WORLD_SURFACE,
                (type, level, spawnType, pos, random) -> true,
                RegisterSpawnPlacementsEvent.Operation.AND);
        event.register(CHILD_TYPE, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.WORLD_SURFACE,
                (type, level, spawnType, pos, random) -> true,
                RegisterSpawnPlacementsEvent.Operation.AND);
        event.register(GUARDIAN_TYPE, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.WORLD_SURFACE,
                (type, level, spawnType, pos, random) -> true,
                RegisterSpawnPlacementsEvent.Operation.AND);
    }

    private static AttributeSupplier.Builder banditAttributes() {
        return new AttributeSupplier.Builder()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.23D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    private static AttributeSupplier.Builder childAttributes() {
        return new AttributeSupplier.Builder()
                .add(Attributes.MAX_HEALTH, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.2D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D);
    }

    private static AttributeSupplier.Builder guardianAttributes() {
        return new AttributeSupplier.Builder()
                .add(Attributes.MAX_HEALTH, 120.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.FOLLOW_RANGE, 20.0D);
    }
}
