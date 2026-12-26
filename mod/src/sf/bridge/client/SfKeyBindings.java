package sf.bridge.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/**
 * 模组键位。
 *
 * <p>闪避默认绑 {@code R}，可在「选项 → 控制」里改。闪避只做位移和动画，
 * 不给无敌帧、不减伤（按用户口径）。</p>
 */
public final class SfKeyBindings {

    private SfKeyBindings() {
    }

    /** 闪避（默认 R）。 */
    public static final KeyMapping DODGE = new KeyMapping(
            "key.sfbridge.dodge",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.sfbridge");
}
