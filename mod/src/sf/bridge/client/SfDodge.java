package sf.bridge.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

/**
 * 闪避：按 {@code R} 向当前移动方向（静止时朝视线）快速位移。
 *
 * <p>口径（用户确认）：</p>
 * <ul>
 *   <li>只位移 + 播动画，<b>不给无敌帧、不减伤</b>；</li>
 *   <li>总位移约 2.5 格，分 8 tick 完成（每 tick 0.3125 格）；</li>
 *   <li>冷却 24 tick（1.2 秒），冷却中按键无效，也不播动画；</li>
 *   <li>顺手清空下落距离，避免闪避落地摔伤。</li>
 * </ul>
 */
public final class SfDodge {

    /** 冷却 24 tick = 1.2 秒。 */
    private static final int COOLDOWN_TICKS = 24;
    /** 位移持续 8 tick。 */
    private static final int DASH_TICKS = 8;
    /** 每 tick 位移量：8 × 0.3125 ≈ 2.5 格。 */
    private static final double STEP = 0.3125D;

    private static int cooldown;
    private static int dashTicks;
    private static Vec3 direction = Vec3.ZERO;

    private SfDodge() {
    }

    /** 客户端每 tick 调用。 */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (cooldown > 0) {
            cooldown--;
        }
        if (player == null) {
            dashTicks = 0;
            return;
        }

        // 按键：冷却结束且不在界面里才生效
        while (SfKeyBindings.DODGE.consumeClick()) {
            if (cooldown > 0 || mc.screen != null || player.isSpectator()) {
                continue;
            }
            Vec3 motion = player.getDeltaMovement();
            double dx = motion.x;
            double dz = motion.z;
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len < 0.01D) {
                Vec3 look = player.getLookAngle();
                dx = look.x;
                dz = look.z;
                len = Math.sqrt(dx * dx + dz * dz);
                if (len < 1.0E-4D) {
                    continue;
                }
            }
            direction = new Vec3(dx / len, 0.0D, dz / len);
            dashTicks = DASH_TICKS;
            cooldown = COOLDOWN_TICKS;
            player.resetFallDistance();
            SfPlayerAnimator.playDodge();
        }

        if (dashTicks > 0) {
            dashTicks--;
            player.resetFallDistance();
            player.move(MoverType.SELF, direction.scale(STEP));
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, motion.y, motion.z);
        }
    }

    /** 剩余冷却（tick），供 HUD / 调试使用。 */
    public static int cooldown() {
        return cooldown;
    }

    /** 是否正在位移。 */
    public static boolean dashing() {
        return dashTicks > 0;
    }
}
