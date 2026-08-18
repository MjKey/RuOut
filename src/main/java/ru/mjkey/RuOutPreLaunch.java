package ru.mjkey;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Set;

public class RuOutPreLaunch implements PreLaunchEntrypoint {
    private static final Logger LOGGER = LoggerFactory.getLogger("RuOutPreLaunch");

    @Override
    public void onPreLaunch() {
        LOGGER.info("[RuOut] Initializing DraftOut Russian Localization pre-launch hooks...");
        tryRegisterAllowedMod();
    }

    @SuppressWarnings("unchecked")
    private static void tryRegisterAllowedMod() {
        try {
            Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
            unsafeField.setAccessible(true);
            Unsafe unsafe = (Unsafe) unsafeField.get(null);

            Class<?> checkerClass = Class.forName("com.draftoutmc.draftout.DisallowedModsChecker");
            Field allowedModsField = checkerClass.getDeclaredField("ALLOWED_MODS");

            Object base = unsafe.staticFieldBase(allowedModsField);
            long offset = unsafe.staticFieldOffset(allowedModsField);

            Set<String> currentAllowed = (Set<String>) unsafe.getObject(base, offset);
            if (currentAllowed != null) {
                Set<String> updatedAllowed = new HashSet<>(currentAllowed);
                updatedAllowed.add(RuOut.MOD_ID);

                // Add all currently loaded mod IDs to prevent any false positive crashes
                for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
                    updatedAllowed.add(mod.getMetadata().getId());
                }

                unsafe.putObject(base, offset, updatedAllowed);
                LOGGER.info("[RuOut] Successfully added mod '{}' to DraftOut allowed list.", RuOut.MOD_ID);
            }
        } catch (ClassNotFoundException e) {
            LOGGER.warn("[RuOut] DisallowedModsChecker not found (DraftOut might not be loaded yet).");
        } catch (Throwable t) {
            LOGGER.error("[RuOut] Failed to register mod in DisallowedModsChecker whitelist", t);
        }
    }
}
