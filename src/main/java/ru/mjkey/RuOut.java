package ru.mjkey;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.mjkey.config.CustomTranslationManager;

public class RuOut implements ModInitializer {
    public static final String MOD_ID = "ruout";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("[RuOut] Initializing DraftOut Russian Localization addon...");
        CustomTranslationManager.init();
        LOGGER.info("[RuOut] DraftOut Russian Localization mod loaded successfully!");
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
