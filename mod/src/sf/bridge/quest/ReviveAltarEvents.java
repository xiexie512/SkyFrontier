package sf.bridge.quest;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import sf.bridge.block.SFBlocks;
import sf.bridge.entity.ChildEntity;
import sf.bridge.entity.SFEntities;
import sf.bridge.item.SFItems;

import java.util.UUID;

/**
 * 同伴复活闭环。
 *
 * 流程：
 *  1. 已招募的 {@link ChildEntity} 倒下（{@link LivingDeathEvent}）：把主人玩家 NBT 的
 *     companion:revive_ready 置 1；recruited / level / type 保留，不重置。
 *  2. 玩家在复活祭坛（sfbridge:revive_altar）上右键（{@link PlayerInteractEvent.RightClickBlock}）：
 *     - 归属校验：玩家已招募同伴且处于复活就绪状态；
 *     - 场地条件：祭坛上方有可放置空间；
 *     - 消耗校验：按同伴等级扣除背包草药 / 啤酒花，不足则提示并中止；
 *     - 通过后在祭坛上方重新生成 ChildEntity，按原等级绑定主人，清掉 revive_ready。
 *
 * 消耗档位（离线可闭环，仅扣背包物品）：
 *  - 1 级：2 草药；
 *  - 2 级：2 草药 + 2 啤酒花；
 *  - 3 级：3 草药 + 3 啤酒花。
 */
public final class ReviveAltarEvents {

    private ReviveAltarEvents() {
    }

    /** 同伴倒下：写主人玩家复活就绪状态位。 */
    @SubscribeEvent
    public static void onCompanionDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim == null || victim.level().isClientSide) {
            return;
        }
        if (!(victim instanceof ChildEntity child) || !child.isCompanion()) {
            return;
        }
        UUID ownerId = child.getOwnerUuid();
        if (ownerId == null) {
            return;
        }
        if (!(victim.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        ServerPlayer owner = serverLevel.getPlayers(p -> ownerId.equals(p.getUUID())).stream()
                .findFirst().orElse(null);
        if (owner == null) {
            // 主人离线：状态留待其在线时由祭坛逻辑补齐，此处不写。
            return;
        }
        SfQuestCounter.setInt(owner, "companion:revive_ready", 1);
    }

    /** 右键复活祭坛：校验归属 / 场地 / 消耗后在上方重新生成同伴。 */
    @SubscribeEvent
    public static void onRightClickAltar(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (player == null || player.level().isClientSide) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = player.level().getBlockState(pos);
        if (SFBlocks.REVIVE_ALTAR_BLOCK == null || !state.is(SFBlocks.REVIVE_ALTAR_BLOCK)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        int recruited = SfQuestCounter.get(player, "companion:recruited");
        if (recruited == 0) {
            player.displayClientMessage(Component.literal("你还没有可复活的同伴。"), true);
            return;
        }
        if (SfQuestCounter.get(player, "companion:revive_ready") != 1) {
            player.displayClientMessage(Component.literal("同伴仍在身边，无需复活。"), true);
            return;
        }

        int level = SfQuestCounter.get(player, "companion:level");
        if (level < 1) {
            level = 1;
        }

        // 消耗档位
        int herbCost = level >= 3 ? 3 : 2;
        int hopCost = level >= 2 ? (level >= 3 ? 3 : 2) : 0;

        int herbHave = countItem(player, SFItems.HERB_ITEM);
        if (herbHave < herbCost) {
            player.displayClientMessage(Component.literal(
                    "复活同伴需要 " + herbCost + " 个草药（已有 " + herbHave + " 个）。"), true);
            return;
        }
        if (hopCost > 0) {
            int hopHave = countItem(player, SFItems.HOP_ITEM);
            if (hopHave < hopCost) {
                player.displayClientMessage(Component.literal(
                        "复活同伴需要 " + hopCost + " 个啤酒花（已有 " + hopHave + " 个）。"), true);
                return;
            }
        }

        // 场地条件：祭坛上方两格需为空气 / 可替换，否则不占位。
        BlockPos spawnPos = pos.above();
        if (!serverLevel.getBlockState(spawnPos).isAir()
                || !serverLevel.getBlockState(spawnPos.above()).isAir()) {
            player.displayClientMessage(Component.literal("祭坛上方空间不足，无法复活同伴。"), true);
            return;
        }

        ChildEntity child = SFEntities.CHILD_TYPE.spawn(serverLevel, spawnPos, MobSpawnType.MOB_SUMMONED);
        if (child == null) {
            player.displayClientMessage(Component.literal("祭坛上方空间不足，无法复活同伴。"), true);
            return;
        }

        // 扣除复活消耗，再绑定主人与等级。
        removeItem(player, SFItems.HERB_ITEM, herbCost);
        if (hopCost > 0) {
            removeItem(player, SFItems.HOP_ITEM, hopCost);
        }
        child.setCompanion(player, level);
        SfQuestCounter.setInt(player, "companion:revive_ready", 0);
        player.displayClientMessage(Component.literal("同伴已在祭坛前复活。"), true);
    }

    /** 统计玩家背包（含护甲 / 副手）中指定物品数量。 */
    private static int countItem(Player player, Item item) {
        if (item == null) {
            return 0;
        }
        int total = 0;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    /** 从玩家背包扣除指定数量物品，按槽位逐个扣减。 */
    private static void removeItem(Player player, Item item, int count) {
        if (item == null || count <= 0) {
            return;
        }
        var inventory = player.getInventory();
        int remaining = count;
        for (int i = 0; i < inventory.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                int take = Math.min(remaining, stack.getCount());
                inventory.removeItem(i, take);
                remaining -= take;
            }
        }
    }
}
