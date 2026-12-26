package sf.bridge.client;

import sf.bridge.client.perf.PerfAutoTuner;
import sf.bridge.client.perf.RenderTier;

/**
 * 按当前画质档选择动作资源变体。
 *
 * <p>三档对应三套同名片段：</p>
 * <ul>
 *   <li>低画质 → {@code <id>_lo.animation.json}：去掉挂件骨骼、幅度压小、关键帧减半；</li>
 *   <li>中画质 → {@code <id>.animation.json}：标准骨架；</li>
 *   <li>高画质 → {@code <id>_hi.animation.json}：加复杂骨骼摆动（衣摆 / 披风 / 兜帽布料）。</li>
 * </ul>
 *
 * <p>档位由 {@link PerfAutoTuner} 决定，切换档位后重新进入视野的实体会自动换用新变体。</p>
 */
public final class SfAnimVariants {

    private SfAnimVariants() {
    }

    /** 当前档位对应的文件后缀；中画质为空串。 */
    public static String suffix() {
        try {
            RenderTier tier = PerfAutoTuner.tier();
            return switch (tier) {
                case LOW -> "_lo";
                case HIGH -> "_hi";
                default -> "";
            };
        } catch (Throwable ignored) {
            // 极端情况下（服务端误触）退回标准档
            return "";
        }
    }
}
