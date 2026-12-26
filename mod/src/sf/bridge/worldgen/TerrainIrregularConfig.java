package sf.bridge.worldgen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 11.9 地形自然不规则方块生成的参数表。
 *
 * <p>默认值与提示词 11.9 的 JSON 一致；可在游戏目录下
 * {@code config/sfbridge/terrain_irregular.json} 覆盖任意字段，
 * 缺字段按默认值补齐，读失败整份回退默认值（绝不因为配置写错让世界生成炸掉）。</p>
 */
public record TerrainIrregularConfig(
        boolean enabled,
        boolean surfaceOnly,
        int maxPerChunk,
        double surfaceNoiseScale,
        double mountainThreshold,
        double plainThreshold,
        double mountainDensity,
        double plainDensity,
        double roadEdgeDensity,
        double ruinFloorDensity,
        boolean allowInProtected,
        boolean fixedSeed,
        double slopeRadius,
        double slopeFullScale) {

    private static volatile TerrainIrregularConfig cached;

    public static TerrainIrregularConfig defaults() {
        return new TerrainIrregularConfig(
                true,
                true,
                48,
                0.18,
                0.55,
                0.72,
                0.42,
                0.12,
                0.28,
                0.35,
                false,
                true,
                2.0,
                8.0);
    }

    public static TerrainIrregularConfig get() {
        TerrainIrregularConfig local = cached;
        if (local == null) {
            local = load();
            cached = local;
        }
        return local;
    }

    /** 供调试命令/测试热重载用。 */
    public static void invalidate() {
        cached = null;
    }

    private static TerrainIrregularConfig load() {
        TerrainIrregularConfig d = defaults();
        Path file = Path.of("config", "sfbridge", "terrain_irregular.json");
        if (!Files.isRegularFile(file)) {
            return d;
        }
        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            JsonObject o = JsonParser.parseString(text).getAsJsonObject();
            return new TerrainIrregularConfig(
                    bool(o, "enabled", d.enabled()),
                    bool(o, "surface-only", d.surfaceOnly()),
                    integer(o, "max-per-chunk", d.maxPerChunk()),
                    number(o, "surfaceNoiseScale", d.surfaceNoiseScale()),
                    number(o, "mountainThreshold", d.mountainThreshold()),
                    number(o, "plainThreshold", d.plainThreshold()),
                    number(o, "mountainDensity", d.mountainDensity()),
                    number(o, "plainDensity", d.plainDensity()),
                    number(o, "roadEdgeDensity", d.roadEdgeDensity()),
                    number(o, "ruinFloorDensity", d.ruinFloorDensity()),
                    bool(o, "allow-in-protected", d.allowInProtected()),
                    bool(o, "fixed-seed", d.fixedSeed()),
                    number(o, "slope-radius", d.slopeRadius()),
                    number(o, "slope-full-scale", d.slopeFullScale()));
        } catch (Exception e) {
            System.out.println("[SFBridge] terrain_irregular.json 解析失败，回退默认值: " + e);
            return d;
        }
    }

    private static boolean has(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull();
    }

    private static boolean bool(JsonObject o, String key, boolean fallback) {
        return has(o, key) ? o.get(key).getAsBoolean() : fallback;
    }

    private static int integer(JsonObject o, String key, int fallback) {
        return has(o, key) ? o.get(key).getAsInt() : fallback;
    }

    private static double number(JsonObject o, String key, double fallback) {
        return has(o, key) ? o.get(key).getAsDouble() : fallback;
    }
}
