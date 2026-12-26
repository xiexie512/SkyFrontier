package sf.bridge.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * 18.2 遗迹钥匙。
 *
 * <p>十把钥匙各对应一处遗迹与一位 Boss：在遗迹核心（{@code sfbridge:ruin_core}）上右键上交，
 * 消耗一把，直接在遗迹深处召唤对应 Boss；已经打赢过的那一把再次上交，则是把它叫回来。</p>
 */
public class KeyItem extends Item {

    private final String bossId;
    private final String ruinZh;
    private final String ruinEn;

    public KeyItem(Properties properties, String bossId, String ruinZh, String ruinEn) {
        super(properties);
        this.bossId = bossId;
        this.ruinZh = ruinZh;
        this.ruinEn = ruinEn;
    }

    public String bossId() {
        return bossId;
    }

    public String ruinZh() {
        return ruinZh;
    }

    public String ruinEn() {
        return ruinEn;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.sfbridge.key.ruin", ruinZh).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.sfbridge.key.use").withStyle(ChatFormatting.DARK_GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
