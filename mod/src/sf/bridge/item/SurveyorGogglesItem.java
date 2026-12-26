package sf.bridge.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import sf.bridge.irregular.IrregularBlockBase;
import sf.bridge.irregular.IrregularBlockEntity;
import sf.bridge.physics.IrregularBlockProps;

/**
 * 11.6 A4 护目镜的<b>自包含替代实现</b>：右键任意方块，报一次结构读数。
 *
 * <p>报的内容就是物理/破损系统真正会用到的那几个数，方便在游戏里核对：</p>
 * <ul>
 *   <li>硬度（与挖掘、掉落、L0/L1 判定同源，走 {@link IrregularBlockProps#hardnessOf}）；</li>
 *   <li>原版 destroySpeed（用来反查折算是否合理）；</li>
 *   <li>破损等级 0–4（走方块状态 {@link IrregularBlockBase#FRACTURE}）；</li>
 *   <li>剩余材料比例（走方块实体 material，缺了就报 1.00）；</li>
 *   <li>质量估算（硬度 → 密度 → 质量，与 {@code MassDelegate} 同一套口径）。</li>
 * </ul>
 *
 * <p>不依赖 Aeronautics 的 goggles，也不改任何渲染，纯读数据、发一条聊天栏消息。</p>
 */
public class SurveyorGogglesItem extends Item {

    public SurveyorGogglesItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockState state = level.getBlockState(context.getClickedPos());
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        Block block = state.getBlock();
        float hardness = IrregularBlockProps.hardnessOf(block);
        float destroySpeed = block.defaultDestroyTime();

        int fracture = -1;
        if (state.hasProperty(IrregularBlockBase.FRACTURE)) {
            fracture = state.getValue(IrregularBlockBase.FRACTURE);
        }
        float material = 1.0f;
        BlockEntity be = level.getBlockEntity(context.getClickedPos());
        if (be instanceof IrregularBlockEntity irregular) {
            material = irregular.material();
        }
        double mass = sf.bridge.physics.MassDelegate.massOf(hardness, Math.max(0, fracture));

        player.displayClientMessage(Component.literal("—— 结构读数 ——").withStyle(ChatFormatting.GOLD), false);
        player.displayClientMessage(line("方块", block.getName().getString()), false);
        player.displayClientMessage(line("硬度", String.format("%.2f", hardness)), false);
        player.displayClientMessage(line("destroySpeed", String.format("%.2f", destroySpeed)), false);
        player.displayClientMessage(line("破损等级", fracture < 0 ? "不适用（非不规则方块）" : fracture + " / 4"), false);
        player.displayClientMessage(line("剩余材料", String.format("%.2f", material)), false);
        player.displayClientMessage(line("质量估算", String.format("%.1f kg", mass)), false);

        // 顺手做一次耐久消耗，避免当成无限次数的读取器
        if (!player.getAbilities().instabuild && context.getItemInHand().isDamageableItem()) {
            net.minecraft.world.entity.EquipmentSlot slot =
                    context.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND
                            ? net.minecraft.world.entity.EquipmentSlot.MAINHAND
                            : net.minecraft.world.entity.EquipmentSlot.OFFHAND;
            context.getItemInHand().hurtAndBreak(1, player, slot);
        }
        return InteractionResult.SUCCESS;
    }

    private static Component line(String key, String value) {
        return Component.literal("· " + key + "：").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(value).withStyle(ChatFormatting.WHITE));
    }
}
