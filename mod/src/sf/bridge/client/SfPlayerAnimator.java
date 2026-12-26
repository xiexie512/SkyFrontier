package sf.bridge.client;

import dev.kosmx.playerAnim.api.IPlayable;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import sf.bridge.SFBridge;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 玩家动作层。
 *
 * <p>走 Player Animator（KosmX）的动画层，不改原版模型代码。片段放在
 * {@code assets/sfbridge/player_animations/*.json}（emotecraft 格式），
 * 状态推导与实体动作同一套口径：</p>
 *
 * <p>死亡 &gt; 受击 &gt; 闪避 &gt; 拉弓 / 格挡 &gt; 涉水 &gt; 车船 &gt; 空中 &gt; 攻击 &gt; 跑 / 走 / 站。</p>
 *
 * <p>所有玩家都会被推导，因此多人服里别人也能看到你的动作；闪避位移是本地执行的，
 * 位置仍按正常移动包同步。</p>
 */
public final class SfPlayerAnimator {

    /** 动作层 id，与片段命名空间一致。 */
    private static final ResourceLocation LAYER =
            ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, "player_base");

    /** 每个玩家当前播放的片段名，用于去重。 */
    private static final Map<UUID, String> PLAYING = new HashMap<>();
    /** 攻击动作保持 tick，避免原版 6 tick 挥臂把 10 tick 的片段截断。 */
    private static final Map<UUID, Integer> ATTACK_HOLD = new HashMap<>();

    private static boolean initialised;
    private static int dodgeTicks;

    private SfPlayerAnimator() {
    }

    /** 客户端初始化：注册动画层工厂。 */
    public static void init() {
        if (initialised) {
            return;
        }
        initialised = true;
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 1200,
                player -> new ModifierLayer<>());
    }

    /** 闪避时调用，保证 8 tick 内播闪避片段。 */
    static void playDodge() {
        dodgeTicks = 8;
    }

    /** 客户端每 tick 刷一遍所有可见玩家。 */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (dodgeTicks > 0) {
            dodgeTicks--;
        }
        for (Player player : mc.level.players()) {
            if (!(player instanceof AbstractClientPlayer clientPlayer)) {
                continue;
            }
            apply(clientPlayer);
        }
    }

    private static String resolve(Player player) {
        UUID id = player.getUUID();
        Integer hold = ATTACK_HOLD.get(id);
        if (player.swinging) {
            ATTACK_HOLD.put(id, 10);
            hold = 10;
        } else if (hold != null && hold > 0) {
            hold--;
            ATTACK_HOLD.put(id, hold);
        }

        if (player.isDeadOrDying()) {
            return "death";
        }
        if (player.hurtTime > 0) {
            return "hurt";
        }
        if (player == Minecraft.getInstance().player && dodgeTicks > 0) {
            return "dodge";
        }
        if (player.isBlocking()) {
            return "block";
        }
        if (player.isUsingItem()
                && (player.getUseItem().getItem() instanceof BowItem
                || player.getUseItem().getItem() instanceof CrossbowItem)) {
            return "bow";
        }
        if (player.isPassenger()) {
            return "sit";
        }
        if (player.isSwimming() || player.isInWater()) {
            return "swim";
        }
        if (!player.onGround()) {
            return player.getDeltaMovement().y < -0.08D ? "fall" : "jump";
        }
        if (hold != null && hold > 0) {
            return "attack";
        }
        double horizontal = player.getDeltaMovement().horizontalDistanceSqr();
        if (horizontal > 0.0035D) {
            return player.isSprinting() ? "run" : "walk";
        }
        return "idle";
    }

    @SuppressWarnings("unchecked")
    private static void apply(AbstractClientPlayer player) {
        IAnimation raw = PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER);
        if (!(raw instanceof ModifierLayer<?> layer)) {
            return;
        }
        ModifierLayer<IAnimation> animLayer = (ModifierLayer<IAnimation>) layer;

        // 片段播完：layer 失活，清掉记录以便下次重新触发
        if (!animLayer.isActive()) {
            PLAYING.remove(player.getUUID());
        }

        String clip = resolve(player);
        if (clip.equals(PLAYING.get(player.getUUID()))) {
            return;
        }

        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, clip);
        IPlayable anim = PlayerAnimationRegistry.getAnimation(id);
        if (!(anim instanceof KeyframeAnimation keyframe)) {
            // 片段缺失（资源包未加载 / 格式不对）时不报错，保持原版动作
            return;
        }
        KeyframeAnimationPlayer next = new KeyframeAnimationPlayer(keyframe);
        if (animLayer.isActive()) {
            animLayer.replaceAnimationWithFade(
                    AbstractFadeModifier.standardFadeIn(3, Ease.INOUTSINE), next);
        } else {
            animLayer.setAnimation(next);
        }
        PLAYING.put(player.getUUID(), clip);
    }

    /** 调试：清空缓存（重进世界时用）。 */
    static void clear() {
        PLAYING.clear();
        ATTACK_HOLD.clear();
        dodgeTicks = 0;
    }
}
