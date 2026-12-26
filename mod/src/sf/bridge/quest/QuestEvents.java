package sf.bridge.quest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/**
 * 服务端任务进度事件监听。
 * 挂在 NeoForge 游戏事件总线；只在服务端写计数，客户端不下发状态。
 */
public final class QuestEvents {

    private QuestEvents() {
    }

    /** 玩家击杀生物：按实体类型累计击杀计数。 */
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim == null || victim.level().isClientSide) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof Player player)) {
            return;
        }
        String typeId = EntityType.getKey(victim.getType()).toString();
        SfQuestCounter.increment(player, "kill:" + typeId, 1);
    }

    /** 玩家拾取物品：按物品类型累计拾取计数（按堆叠数量）。 */
    @SubscribeEvent
    public static void onPickup(ItemEntityPickupEvent.Post event) {
        Player player = event.getPlayer();
        if (player == null || player.level().isClientSide) {
            return;
        }
        ItemStack stack = event.getCurrentStack();
        if (stack.isEmpty()) {
            return;
        }
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        SfQuestCounter.increment(player, "pickup:" + itemId, stack.getCount());
    }
}
