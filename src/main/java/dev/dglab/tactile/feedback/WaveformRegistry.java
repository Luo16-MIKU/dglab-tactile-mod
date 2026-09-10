package dev.dglab.tactile.feedback;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 波形库：从模组资源 {@code /assets/dglab_tactile/waveforms/coyote.json} 加载官方波形数据，
 * 每个条目结构为 { id, label: { cn, en }, frames: [... ] }。
 */
public final class WaveformRegistry {
    private final Map<String, Waveform> byId = new LinkedHashMap<>();

    public static WaveformRegistry load() {
        WaveformRegistry registry = new WaveformRegistry();
        try (InputStream in = WaveformRegistry.class.getResourceAsStream("/assets/dglab_tactile/waveforms/coyote.json")) {
            if (in != null) {
                JsonElement root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                registry.parse(root);
            }
        } catch (Exception ignored) {
        }
        return registry;
    }

    private void parse(JsonElement root) {
        if (root == null || !root.isJsonArray()) {
            return;
        }
        for (JsonElement e : root.getAsJsonArray()) {
            if (!e.isJsonObject()) {
                continue;
            }
            JsonObject o = e.getAsJsonObject();
            String id = o.get("id").getAsString();
            String cn = "", en = "";
            if (o.has("label") && o.get("label").isJsonObject()) {
                JsonObject label = o.get("label").getAsJsonObject();
                cn = label.has("cn") ? label.get("cn").getAsString() : "";
                en = label.has("en") ? label.get("en").getAsString() : "";
            }
            List<String> frames = new ArrayList<>();
            if (o.has("frames") && o.get("frames").isJsonArray()) {
                JsonArray arr = o.get("frames").getAsJsonArray();
                for (JsonElement f : arr) {
                    frames.add(f.getAsString());
                }
            }
            byId.put(id, new Waveform(id, cn, en, frames));
        }
    }

    public Waveform get(String id) {
        return byId.get(id);
    }

    public boolean isEmpty() {
        return byId.isEmpty();
    }

    public int size() {
        return byId.size();
    }
}