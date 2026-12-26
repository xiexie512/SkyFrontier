package sf.bridge.ruin;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.RegisterEvent;
import sf.bridge.SFBridge;
import sf.bridge.entity.boss.BossProfile;
import sf.bridge.item.KeyItem;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 18.2 十把遗迹钥匙。
 *
 * <p>一处遗迹一把钥匙、一把钥匙一位 Boss：九位守护者 + 遗迹守卫。
 * 钥匙不落配方、不做合成顺序，靠遗迹里的箱子/守护者掉落获得，
 * 在遗迹核心（{@code sfbridge:ruin_core}）上交后召唤对应 Boss。</p>
 */
public final class SFBossKeys {

    /** 一位 Boss 对应的一把钥匙。{@code bossId} 与实体 id 同形（守护者小写 id / {@code ruin_guardian}）。 */
    public record KeyDef(String keyId, String bossId, String ruinZh, String ruinEn) {
    }

    public static final List<KeyDef> DEFS = List.of(
            new KeyDef("key_stone_mason", BossProfile.STONE_MASON.id(), "石匠的旧院", "The Mason's Old Yard"),
            new KeyDef("key_grove_ranger", BossProfile.GROVE_RANGER.id(), "林子边的哨位", "The Post at the Grove"),
            new KeyDef("key_tide_fisher", BossProfile.TIDE_FISHER.id(), "退水的鱼梁", "The Weir Left by the Tide"),
            new KeyDef("key_grave_keeper", BossProfile.GRAVE_KEEPER.id(), "无名的墓园", "The Nameless Graveyard"),
            new KeyDef("key_courier", BossProfile.COURIER.id(), "半途的驿站", "The Halfway Station"),
            new KeyDef("key_artificer", BossProfile.ARTIFICER.id(), "停工的工坊", "The Workshop That Stopped"),
            new KeyDef("key_gardener", BossProfile.GARDENER.id(), "荒了的园子", "The Overgrown Garden"),
            new KeyDef("key_bridge_warden", BossProfile.BRIDGE_WARDEN.id(), "断桥的守屋", "The Hut by the Broken Bridge"),
            new KeyDef("key_star_scholar", BossProfile.STAR_SCHOLAR.id(), "观星的高台", "The High Seat of Star-Watching"),
            new KeyDef("key_ruin_guardian", "ruin_guardian", "最深的那间屋", "The Deepest Room"));

    private static final Map<String, Item> BY_KEY_ID = new LinkedHashMap<>();

    private SFBossKeys() {
    }

    public static void registerKeys(RegisterEvent event) {
        for (KeyDef def : DEFS) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, def.keyId());
            event.register(Registries.ITEM, id, () -> {
                Item item = new KeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE),
                        def.bossId(), def.ruinZh(), def.ruinEn());
                BY_KEY_ID.put(def.keyId(), item);
                return item;
            });
        }
    }

    /** 创造栏/命令补全用的全部钥匙物品（注册完成后才有值）。 */
    public static List<Item> items() {
        return new ArrayList<>(BY_KEY_ID.values());
    }

    /** 从物品栈反解 Boss id；不是钥匙返回 null。 */
    public static String bossIdOf(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof KeyItem key)) {
            return null;
        }
        return key.bossId();
    }

    public static String ruinNameOf(ItemStack stack) {
        if (stack != null && !stack.isEmpty() && stack.getItem() instanceof KeyItem key) {
            return key.ruinZh();
        }
        return "一处遗迹";
    }
}
