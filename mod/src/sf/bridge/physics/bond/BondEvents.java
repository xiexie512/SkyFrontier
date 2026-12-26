package sf.bridge.physics.bond;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import sf.bridge.SFBridge;
import sf.bridge.block.SFBlocks;
import sf.bridge.item.FragmentMaterial;
import sf.bridge.item.SFDataComponents;

import java.util.ArrayList;
import java.util.List;

/**
 * 11.12 背包内黏合。
 *
 * <p>手持黏合剂（黏液球 / 蜂蜜瓶 / 强力胶）右键空气：把背包里所有带小数材料组件的
 * 同类碎块按 {@link BondEvaluator} 合成一份，消耗 1 个黏合剂。</p>
 *
 * <p>为什么做成「一次合并全部同类」而不是逐个拖拽：碎块材料量是浮点数，
 * 原版合成台按物品 id 匹配、读不到数据组件，做不出真正的浮点合并；
 * 右键合并能保证「整数部分与小数字节不拆开」的口径不被破坏。</p>
 */
@EventBusSubscriber(modid = SFBridge.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class BondEvents {

    private BondEvents() {
    }

    @SubscribeEvent
    public static void onUseBinder(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide) {
            return;
        }
        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        BinderType binder = binderOf(held);
        if (binder == null) {
            return;
        }

        List<Integer> slots = new ArrayList<>();
        List<BondFragment> fragments = new ArrayList<>();
        float worstFracture = 0.0f;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            FragmentMaterial material = materialOf(stack);
            if (material == null || material.isEmpty()) {
                continue;
            }
            slots.add(i);
            fragments.add(new BondFragment("sfbridge:irregular_rock",
                    material.amount(), material.hardness(), material.fractureLevel()));
            worstFracture = Math.max(worstFracture, material.fractureLevel());
        }

        if (slots.size() < 2) {
            player.displayClientMessage(Component.literal("§7手里没有可以合起来的东西。"), true);
            return;
        }

        BondResult result = BondEvaluator.evaluate(fragments, binder);
        if (!result.success()) {
            player.displayClientMessage(Component.literal("§7合不起来：" + result.note()), true);
            return;
        }

        // 先清掉参与的碎块，再放回一份合并结果。
        for (int slot : slots) {
            player.getInventory().setItem(slot, ItemStack.EMPTY);
        }
        ItemStack merged = new ItemStack(SFBlocks.IRREGULAR_ROCK_ITEM);
        merged.set(SFDataComponents.FRAGMENT_MATERIAL,
                new FragmentMaterial(result.totalMaterial(), result.resultHardness(), (int) worstFracture));
        player.getInventory().placeItemBackInInventory(merged);

        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }

        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.6F, 1.2F);
            serverLevel.sendParticles(ParticleTypes.ITEM_SLIME,
                    player.getX(), player.getY() + 1.0D, player.getZ(),
                    8, 0.3D, 0.3D, 0.3D, 0.02D);
        }
        player.displayClientMessage(Component.literal(String.format(java.util.Locale.ROOT,
                "§a合成了 %.2f 份，硬度 %.2f，韧性 %.2f，%d 刻后定住（视野里看不出差别，手感会变）。",
                result.totalMaterial(), result.resultHardness(), result.resultToughness(),
                result.cureTicks())), false);
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            serverPlayer.inventoryMenu.broadcastChanges();
        }
    }

    /** 手持物对应的黏合剂类型；不是黏合剂返回 null。 */
    public static BinderType binderOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        if (stack.is(Items.SLIME_BALL)) {
            return BinderType.SLIME_BALL;
        }
        if (stack.is(Items.HONEY_BOTTLE)) {
            return BinderType.HONEY_BOTTLE;
        }
        if (stack.getItem() == sf.bridge.item.SFItems.STRONG_GLUE_ITEM) {
            return BinderType.STRONG_GLUE;
        }
        return null;
    }

    private static FragmentMaterial materialOf(ItemStack stack) {
        if (stack == null || stack.isEmpty() || SFDataComponents.FRAGMENT_MATERIAL == null) {
            return null;
        }
        return stack.get(SFDataComponents.FRAGMENT_MATERIAL);
    }
}
