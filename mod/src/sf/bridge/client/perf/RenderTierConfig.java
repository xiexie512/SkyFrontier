package sf.bridge.client.perf;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 11.14 三档画质与自动调优的配置（{@code config/sfbridge/render_tier.json}）。
 *
 * <p>字段含义：</p>
 * <ul>
 *   <li>{@code mode}：auto / low / medium / high —— auto 表示让探测决定；</li>
 *   <li>{@code autoTune}：是否允许按 FPS 自动升降档（<b>总开关，关掉后一切不动</b>）；</li>
 *   <li>{@code sampleSeconds}：采样间隔，10–60 秒，默认 15；</li>
 *   <li>{@code targetFps}：目标帧率，默认 60。</li>
 * </ul>
 */
public final class RenderTierConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FMLPaths.CONFIGDIR.get().resolve("sfbridge/render_tier.json");

    public String mode = "auto";
    public boolean autoTune = true;
    public int sampleSeconds = 15;
    public int targetFps = 60;
    /** 允许的视距上限（按档位再收一次，防止自动调优把视距拉到爆内存）。 */
    public int maxRenderDistance = 12;

    public static RenderTierConfig load() {
        if (!Files.exists(PATH)) {
            RenderTierConfig fresh = new RenderTierConfig();
            fresh.save();
            return fresh;
        }
        try {
            String text = Files.readString(PATH);
            RenderTierConfig cfg = GSON.fromJson(text, RenderTierConfig.class);
            return cfg == null ? new RenderTierConfig() : cfg;
        } catch (IOException | RuntimeException e) {
            return new RenderTierConfig();
        }
    }

    public void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(this));
        } catch (IOException ignored) {
            // 写不了配置不该拦住游戏，下次启动再试
        }
    }

    public RenderTier tier() {
        return RenderTier.byName(mode);
    }
}
