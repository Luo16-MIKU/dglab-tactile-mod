package dev.dglab.tactile;

import dev.dglab.tactile.config.ModConfig;
import dev.dglab.tactile.feedback.FeedbackCoordinator;
import dev.dglab.tactile.feedback.WaveformRegistry;
import dev.dglab.tactile.item.ModItems;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DglabTactileMod implements ModInitializer {

    public static final String MOD_ID = "dglab_tactile";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static ModConfig CONFIG;

    @Override
    public void onInitialize() {
        CONFIG = ModConfig.load();
        WaveformRegistry waves = WaveformRegistry.load();
        FeedbackCoordinator.getInstance().init(CONFIG);
        ModItems.registerAll(CONFIG, waves);

        LOGGER.info("[DGLab Tactile] 初始化完成，加载波形 {} 条", waves.size());
    }
}