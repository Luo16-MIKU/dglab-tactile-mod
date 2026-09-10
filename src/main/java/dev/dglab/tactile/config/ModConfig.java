package dev.dglab.tactile.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/** 简单 JSON 配置，保存在 config/dglab_tactile.json */
public final class ModConfig {
    public String relayUrl = "wss://trex.dungeon-lab.cn/v4";
    public int maxIntensity = 50;
    public int intensityValue = 30;
    public int addDelta = 5;
    public int tempValue = 60;
    public int tempDurationMs = 3000;
    public int pulseDurationMs = 3000;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static ModConfig load() {
        Path path = path();
        if (Files.exists(path)) {
            try {
                return GSON.fromJson(Files.readString(path), ModConfig.class);
            } catch (IOException ignored) {
            }
        }
        ModConfig config = new ModConfig();
        config.save(path);
        return config;
    }

    public void save() {
        save(path());
    }

    private void save(Path path) {
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(this), StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException ignored) {
        }
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("dglab_tactile.json");
    }
}