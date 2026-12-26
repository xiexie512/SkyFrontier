package sf.bridge.aero;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.RegisterEvent;
import sf.bridge.SFBridge;

import java.util.EnumMap;
import java.util.Map;

/**
 * 航空学接入注册：三档自制桨叶 + 一个共享方块实体类型。
 *
 * <p>三档共用同一个 {@link BlockEntityType}，因为差异只在参数（由方块决定），
 * 不需要各建一套注册。方块/物品沿用本工程的 {@link RegisterEvent} 写法。</p>
 */
public final class SFAeroBlocks {

    public static BlockEntityType<SfPropellerBlockEntity> PROPELLER_BE;

    private static final Map<PropellerTier, ResourceLocation> IDS = new EnumMap<>(PropellerTier.class);
    private static final Map<PropellerTier, Block> BLOCKS = new EnumMap<>(PropellerTier.class);
    private static final Map<PropellerTier, BlockItem> ITEMS = new EnumMap<>(PropellerTier.class);

    static {
        for (PropellerTier tier : PropellerTier.values()) {
            IDS.put(tier, ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, tier.blockId()));
        }
    }

    private SFAeroBlocks() {
    }

    public static ResourceLocation id(PropellerTier tier) {
        return IDS.get(tier);
    }

    public static Block block(PropellerTier tier) {
        return BLOCKS.get(tier);
    }

    public static BlockItem item(PropellerTier tier) {
        return ITEMS.get(tier);
    }

    /** 挂在 RegisterEvent 的 BLOCK 派发上。 */
    public static void registerBlocks(RegisterEvent event) {
        for (PropellerTier tier : PropellerTier.values()) {
            event.register(Registries.BLOCK, id(tier), () -> {
                Block block = new SfPropellerBlock(tier, SfPropellerBlock.props());
                BLOCKS.put(tier, block);
                return block;
            });
        }
    }

    /** 挂在 RegisterEvent 的 ITEM 派发上。 */
    public static void registerItems(RegisterEvent event) {
        for (PropellerTier tier : PropellerTier.values()) {
            event.register(Registries.ITEM, id(tier), () -> {
                BlockItem item = new BlockItem(block(tier), new Item.Properties());
                ITEMS.put(tier, item);
                return item;
            });
        }
    }

    /** 挂在 RegisterEvent 的 BLOCK_ENTITY_TYPE 派发上。 */
    public static void registerBlockEntities(RegisterEvent event) {
        event.register(Registries.BLOCK_ENTITY_TYPE,
                ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, "propeller"), () -> {
                    // 上游 BE 构造签名是 (类型, 位置, 状态)，这里用 lambda 适配 Builder 的 (位置, 状态) 工厂。
                    PROPELLER_BE = BlockEntityType.Builder.of(
                            (pos, state) -> new SfPropellerBlockEntity(PROPELLER_BE, pos, state),
                            block(PropellerTier.LIGHT),
                            block(PropellerTier.MEDIUM),
                            block(PropellerTier.HEAVY)).build(null);
                    return PROPELLER_BE;
                });
    }
}
