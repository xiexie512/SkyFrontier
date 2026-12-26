package sf.bridge.quest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/**
 * 任务计数框架：把击杀 / 拾取等进度计数持久化到玩家持久化数据。
 *
 * 存储结构：
 *   player.persistentData -> { "sfbridge_counts": { "<key>": int } }
 *
 * key 约定：
 *   kill:<实体类型id>      击杀计数
 *   pickup:<物品id>        拾取计数
 *   后续可扩展 interact:<NPC/方块>、archery:<靶位> 等
 *
 * 说明：JustQuests 原生支持 collect_item / kill_mob 等目标时优先用原生；
 * 本框架只为原生不支持的玩法（射箭命中、自定义 NPC 交互等）提供服务端计数。
 */
public final class SfQuestCounter {

    private static final String ROOT = "sfbridge_counts";

    private SfQuestCounter() {
    }

    private static CompoundTag rootOf(Player player) {
        return player.getPersistentData().getCompound(ROOT);
    }

    public static int get(Player player, String key) {
        CompoundTag root = rootOf(player);
        return root.contains(key) ? root.getInt(key) : 0;
    }

    public static void increment(Player player, String key, int amount) {
        if (player == null || key == null || key.isEmpty() || amount == 0) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        CompoundTag root = data.getCompound(ROOT);
        root.putInt(key, root.getInt(key) + amount);
        data.put(ROOT, root);
    }

    public static void setInt(Player player, String key, int value) {
        if (player == null || key == null || key.isEmpty()) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        CompoundTag root = data.getCompound(ROOT);
        root.putInt(key, value);
        data.put(ROOT, root);
    }

    public static String getString(Player player, String key) {
        CompoundTag root = rootOf(player);
        return root.contains(key) ? root.getString(key) : "";
    }

    public static void setString(Player player, String key, String value) {
        if (player == null || key == null || key.isEmpty()) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        CompoundTag root = data.getCompound(ROOT);
        root.putString(key, value);
        data.put(ROOT, root);
    }

    public static void reset(Player player, String key) {
        CompoundTag data = player.getPersistentData();
        CompoundTag root = data.getCompound(ROOT);
        root.remove(key);
        data.put(ROOT, root);
    }
}
