package sf.bridge.block;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.RegisterEvent;
import sf.bridge.SFBridge;
import sf.bridge.irregular.IrregularRockBlock;
import sf.bridge.irregular.ReinforcedRockBlock;
import sf.bridge.item.SFItems;

/**
 * 苍穹边境自定义方块注册。
 *
 * 本轮落地：
 *  - sfbridge:sf_archery_target  射箭比赛靶（对应支线 side.047 射箭比赛）
 *  - sfbridge:revive_altar       同伴复活祭坛（同伴倒下后在此右键复活）
 *
 * 方块与对应 BlockItem 用同一注册表键，便于在创造栏直接放置；
 * 命中计数由 ArcheryEvents 通过投射物撞击事件写入玩家 NBT；
 * 复活交互由 ReviveAltarEvents 通过右键方块事件处理。
 */
public final class SFBlocks {

    public static final ResourceLocation TARGET = id("sf_archery_target");
    public static final ResourceLocation REVIVE_ALTAR = id("revive_altar");
    public static final ResourceLocation HERB_PLANT = id("sf_herb_plant");
    /** 18.4 门后世界的门（十座共用一种方块，用 boss 0..9 区分落点群系）。 */
    public static final ResourceLocation FRONTIER_PORTAL = id("frontier_portal");
    /** 18.5 资源点：清掉周围守卫后右键开启。 */
    public static final ResourceLocation RESOURCE_NODE = id("resource_node");
    /** 18.2 遗迹核心：上交遗迹钥匙、召唤/复活对应 Boss。 */
    public static final ResourceLocation RUIN_CORE = id("ruin_core");
    public static final ResourceLocation HOP_PLANT = id("sf_hop_plant");
    /** 11.6 蒙皮方块（16 色靠 blockstate color 属性，染料就地改色）。 */
    public static final ResourceLocation ENVELOPE_SKIN = id("envelope_skin");

    /** 不规则普通岩石（硬度 3.2）。 */
    public static final ResourceLocation IRREGULAR_ROCK = id("irregular_rock");
    /** 不规则加固岩石（硬度 6.0）。 */
    public static final ResourceLocation REINFORCED_ROCK = id("reinforced_rock");

    public static Block TARGET_BLOCK;
    public static BlockItem TARGET_ITEM;

    public static Block REVIVE_ALTAR_BLOCK;
    public static BlockItem REVIVE_ALTAR_ITEM;

    public static Block HERB_PLANT_BLOCK;
    public static BlockItem HERB_PLANT_ITEM;

    public static Block FRONTIER_PORTAL_BLOCK;
    public static BlockItem FRONTIER_PORTAL_ITEM;

    public static Block RESOURCE_NODE_BLOCK;
    public static BlockItem RESOURCE_NODE_ITEM;

    public static Block RUIN_CORE_BLOCK;
    public static BlockItem RUIN_CORE_ITEM;

    public static Block HOP_PLANT_BLOCK;
    public static BlockItem HOP_PLANT_ITEM;

    public static Block ENVELOPE_SKIN_BLOCK;
    public static BlockItem ENVELOPE_SKIN_ITEM;

    /** 不规则岩石方块与对应物品。 */
    public static Block IRREGULAR_ROCK_BLOCK;
    public static BlockItem IRREGULAR_ROCK_ITEM;
    public static Block REINFORCED_ROCK_BLOCK;
    public static BlockItem REINFORCED_ROCK_ITEM;

    private SFBlocks() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, path);
    }

    /** 挂在 mod 总线 RegisterEvent 的 BLOCK 派发上调用。 */
    public static void registerBlocks(RegisterEvent event) {
        event.register(Registries.BLOCK, TARGET, () -> {
            TARGET_BLOCK = new Block(BlockBehaviour.Properties.of()
                    .strength(2.0f)
                    .requiresCorrectToolForDrops());
            return TARGET_BLOCK;
        });
        event.register(Registries.BLOCK, REVIVE_ALTAR, () -> {
            REVIVE_ALTAR_BLOCK = new Block(BlockBehaviour.Properties.of()
                    .strength(3.0f)
                    .requiresCorrectToolForDrops());
            return REVIVE_ALTAR_BLOCK;
        });
        event.register(Registries.BLOCK, HERB_PLANT, () -> {
            HERB_PLANT_BLOCK = new SFPlantBlock(() -> SFItems.HERB_ITEM, plantProps());
            return HERB_PLANT_BLOCK;
        });
        event.register(Registries.BLOCK, HOP_PLANT, () -> {
            HOP_PLANT_BLOCK = new SFPlantBlock(() -> SFItems.HOP_ITEM, plantProps());
            return HOP_PLANT_BLOCK;
        });
        event.register(Registries.BLOCK, RUIN_CORE, () -> {
            RUIN_CORE_BLOCK = new Block(BlockBehaviour.Properties.of()
                    .strength(8.0f, 1200.0f)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 7));
            return RUIN_CORE_BLOCK;
        });
        event.register(Registries.BLOCK, FRONTIER_PORTAL, () -> {
            FRONTIER_PORTAL_BLOCK = new FrontierPortalBlock();
            return FRONTIER_PORTAL_BLOCK;
        });
        event.register(Registries.BLOCK, RESOURCE_NODE, () -> {
            RESOURCE_NODE_BLOCK = new ResourceNodeBlock();
            return RESOURCE_NODE_BLOCK;
        });
        event.register(Registries.BLOCK, ENVELOPE_SKIN, () -> {
            ENVELOPE_SKIN_BLOCK = new EnvelopeSkinBlock(BlockBehaviour.Properties.of()
                    .strength(0.2f)
                    .sound(SoundType.WOOL));
            return ENVELOPE_SKIN_BLOCK;
        });
        event.register(Registries.BLOCK, IRREGULAR_ROCK, () -> {
            // 注意：这里不能在方法体里直接 new SableXxx。JVM 校验本方法时就会去加载
            // SableIrregularRockBlock，进而解析它 implements 的 dev.ryanhcode.sable.* 接口，
            // 没装 Sable 的实例必然在注册阶段抛 NoClassDefFoundError。必须走字符串反射。
            Block sable = createSableRock("createIrregular", IrregularRockBlock.props());
            IRREGULAR_ROCK_BLOCK = sable != null ? sable : new IrregularRockBlock(IrregularRockBlock.props());
            return IRREGULAR_ROCK_BLOCK;
        });
        event.register(Registries.BLOCK, REINFORCED_ROCK, () -> {
            Block sable = createSableRock("createReinforced", ReinforcedRockBlock.props());
            REINFORCED_ROCK_BLOCK = sable != null ? sable : new ReinforcedRockBlock(ReinforcedRockBlock.props());
            return REINFORCED_ROCK_BLOCK;
        });
    }

    /** 拿到指定序号的门方块状态（供传送落地时放置回程门）。 */
    public static net.minecraft.world.level.block.state.BlockState frontierPortal(int index) {
        int i = Math.floorMod(index, 10);
        return FRONTIER_PORTAL_BLOCK.defaultBlockState().setValue(FrontierPortalBlock.BOSS, i);
    }

    /** 资源点方块状态。 */
    public static net.minecraft.world.level.block.state.BlockState resourceNode() {
        return RESOURCE_NODE_BLOCK.defaultBlockState();
    }

    /** Sable（子层级物理）是否就位；未装时走不带 Sable 接口的方块实现。 */
    public static boolean sableLoaded() {
        return net.neoforged.fml.ModList.get().isLoaded("sable");
    }

    /**
     * 反射创建带 Sable 接口的方块；未装 Sable、或反射失败时返回 {@code null} 由调用方回退。
     * 全程只用字符串类名，保证没装 Sable 的实例永远不会加载到 dev.ryanhcode.sable.* 类型。
     */
    private static Block createSableRock(String method, net.minecraft.world.level.block.state.BlockBehaviour.Properties props) {
        if (!sableLoaded()) {
            return null;
        }
        try {
            Class<?> factory = Class.forName("sf.bridge.irregular.SableBlockFactory");
            Object block = factory.getMethod(method, net.minecraft.world.level.block.state.BlockBehaviour.Properties.class)
                    .invoke(null, props);
            return block instanceof Block b ? b : null;
        } catch (Throwable t) {
            org.slf4j.LoggerFactory.getLogger("sfbridge").warn("[SFBlocks] Sable 方块创建失败，回退为基础实现：{}", t.toString());
            return null;
        }
    }

    /** 野外采集植株属性：无碰撞、瞬破、可替换、草丛音效。 */
    private static BlockBehaviour.Properties plantProps() {
        return BlockBehaviour.Properties.of()
                .noCollission()
                .instabreak()
                .randomTicks()
                .sound(SoundType.GRASS)
                .replaceable();
    }

    /** 挂在 mod 总线 RegisterEvent 的 ITEM 派发上调用。 */
    public static void registerItems(RegisterEvent event) {
        event.register(Registries.ITEM, TARGET, () -> {
            TARGET_ITEM = new BlockItem(TARGET_BLOCK, new Item.Properties());
            return TARGET_ITEM;
        });
        event.register(Registries.ITEM, REVIVE_ALTAR, () -> {
            REVIVE_ALTAR_ITEM = new BlockItem(REVIVE_ALTAR_BLOCK, new Item.Properties());
            return REVIVE_ALTAR_ITEM;
        });
        event.register(Registries.ITEM, HERB_PLANT, () -> {
            HERB_PLANT_ITEM = new BlockItem(HERB_PLANT_BLOCK, new Item.Properties());
            return HERB_PLANT_ITEM;
        });
        event.register(Registries.ITEM, HOP_PLANT, () -> {
            HOP_PLANT_ITEM = new BlockItem(HOP_PLANT_BLOCK, new Item.Properties());
            return HOP_PLANT_ITEM;
        });
        event.register(Registries.ITEM, RUIN_CORE, () -> {
            RUIN_CORE_ITEM = new BlockItem(RUIN_CORE_BLOCK, new Item.Properties());
            return RUIN_CORE_ITEM;
        });
        event.register(Registries.ITEM, FRONTIER_PORTAL, () -> {
            FRONTIER_PORTAL_ITEM = new BlockItem(FRONTIER_PORTAL_BLOCK, new Item.Properties());
            return FRONTIER_PORTAL_ITEM;
        });
        event.register(Registries.ITEM, RESOURCE_NODE, () -> {
            RESOURCE_NODE_ITEM = new BlockItem(RESOURCE_NODE_BLOCK, new Item.Properties());
            return RESOURCE_NODE_ITEM;
        });
        event.register(Registries.ITEM, ENVELOPE_SKIN, () -> {
            ENVELOPE_SKIN_ITEM = new BlockItem(ENVELOPE_SKIN_BLOCK, new Item.Properties());
            return ENVELOPE_SKIN_ITEM;
        });
        event.register(Registries.ITEM, IRREGULAR_ROCK, () -> {
            IRREGULAR_ROCK_ITEM = new BlockItem(IRREGULAR_ROCK_BLOCK, new Item.Properties());
            return IRREGULAR_ROCK_ITEM;
        });
        event.register(Registries.ITEM, REINFORCED_ROCK, () -> {
            REINFORCED_ROCK_ITEM = new BlockItem(REINFORCED_ROCK_BLOCK, new Item.Properties());
            return REINFORCED_ROCK_ITEM;
        });
    }
}
