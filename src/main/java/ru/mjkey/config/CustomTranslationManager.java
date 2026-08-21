package ru.mjkey.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.locale.Language;
import sun.misc.Unsafe;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class CustomTranslationManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir().resolve("ruout");
    private static final Path CONFIG_FILE = CONFIG_DIR.resolve("custom_translations.json");

    public static final Map<String, String> DEFAULT_RU = new LinkedHashMap<>();
    public static final Map<String, String> DEFAULT_EN = new LinkedHashMap<>();
    public static final Map<String, String> CUSTOM_TRANSLATIONS = new ConcurrentHashMap<>();

    private static boolean initialized = false;

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;

        loadDefaultLanguages();
        load();
        applyToLanguage();
        patchMatchOutcomes();
    }

    private static void loadDefaultLanguages() {
        try (InputStream ruStream = CustomTranslationManager.class.getResourceAsStream("/assets/draftout/lang/ru_ru.json")) {
            if (ruStream != null) {
                Map<String, String> ruMap = GSON.fromJson(new InputStreamReader(ruStream, StandardCharsets.UTF_8), new TypeToken<Map<String, String>>() {}.getType());
                if (ruMap != null) {
                    DEFAULT_RU.putAll(ruMap);
                }
            }
        } catch (Exception e) {
            System.err.println("[RuOut] Error loading default ru_ru.json: " + e);
        }

        try (InputStream enStream = CustomTranslationManager.class.getResourceAsStream("/assets/draftout/lang/en_us.json")) {
            if (enStream != null) {
                Map<String, String> enMap = GSON.fromJson(new InputStreamReader(enStream, StandardCharsets.UTF_8), new TypeToken<Map<String, String>>() {}.getType());
                if (enMap != null) {
                    DEFAULT_EN.putAll(enMap);
                }
            }
        } catch (Exception e) {
            System.err.println("[RuOut] Error loading default en_us.json: " + e);
        }
    }

    public static synchronized void load() {
        CUSTOM_TRANSLATIONS.clear();
        try {
            if (Files.exists(CONFIG_FILE)) {
                String content = Files.readString(CONFIG_FILE, StandardCharsets.UTF_8);
                Map<String, String> map = GSON.fromJson(content, new TypeToken<Map<String, String>>() {}.getType());
                if (map != null) {
                    CUSTOM_TRANSLATIONS.putAll(map);
                }
                System.out.println("[RuOut] Loaded " + CUSTOM_TRANSLATIONS.size() + " custom translations from " + CONFIG_FILE);
            }
        } catch (Exception e) {
            System.err.println("[RuOut] Failed to load custom translations: " + e);
        }
    }

    public static synchronized void save() {
        try {
            if (!Files.exists(CONFIG_DIR)) {
                Files.createDirectories(CONFIG_DIR);
            }
            String json = GSON.toJson(CUSTOM_TRANSLATIONS);
            Files.writeString(CONFIG_FILE, json, StandardCharsets.UTF_8);
            System.out.println("[RuOut] Saved " + CUSTOM_TRANSLATIONS.size() + " custom translations to " + CONFIG_FILE);
        } catch (Exception e) {
            System.err.println("[RuOut] Failed to save custom translations: " + e);
        }
    }

    public static void setTranslation(String key, String value) {
        if (value == null || value.trim().isEmpty() || value.equals(DEFAULT_RU.get(key))) {
            CUSTOM_TRANSLATIONS.remove(key);
        } else {
            CUSTOM_TRANSLATIONS.put(key, value);
        }
        save();
        applyToLanguage();
    }

    public static void resetTranslation(String key) {
        CUSTOM_TRANSLATIONS.remove(key);
        save();
        applyToLanguage();
    }

    public static void resetAll() {
        CUSTOM_TRANSLATIONS.clear();
        save();
        applyToLanguage();
    }

    public static String getEffectiveTranslation(String key) {
        if (CUSTOM_TRANSLATIONS.containsKey(key)) {
            return CUSTOM_TRANSLATIONS.get(key);
        }
        if (DEFAULT_RU.containsKey(key)) {
            return DEFAULT_RU.get(key);
        }
        if (DEFAULT_EN.containsKey(key)) {
            return DEFAULT_EN.get(key);
        }
        return key;
    }

    public static void applyToLanguage() {
        applyToLanguage(Language.getInstance());
    }

    public static void applyToLanguage(Language instance) {
        if (instance == null) return;
        try {
            Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
            unsafeField.setAccessible(true);
            Unsafe unsafe = (Unsafe) unsafeField.get(null);

            Class<?> currentClass = instance.getClass();
            while (currentClass != null && currentClass != Object.class) {
                for (Field f : currentClass.getDeclaredFields()) {
                    if (Map.class.isAssignableFrom(f.getType())) {
                        long offset = unsafe.objectFieldOffset(f);
                        Object obj = unsafe.getObject(instance, offset);
                        if (obj instanceof Map) {
                            @SuppressWarnings("unchecked")
                            Map<String, String> currentMap = (Map<String, String>) obj;
                            Map<String, String> updatedMap = new HashMap<>(currentMap);

                            // For all base RU entries: apply default RU first (overriding any previously injected custom values)
                            for (Map.Entry<String, String> entry : DEFAULT_RU.entrySet()) {
                                updatedMap.put(entry.getKey(), entry.getValue());
                            }
                            // Then apply active custom overrides
                            for (Map.Entry<String, String> entry : CUSTOM_TRANSLATIONS.entrySet()) {
                                updatedMap.put(entry.getKey(), entry.getValue());
                            }

                            unsafe.putObject(instance, offset, updatedMap);
                            System.out.println("[RuOut] Injected " + updatedMap.size() + " translations into Language." + f.getName());
                        }
                    }
                }
                currentClass = currentClass.getSuperclass();
            }
        } catch (Throwable t) {
            System.err.println("[RuOut] Error applying custom translations to Language: " + t);
        }
    }

    public static void patchMatchOutcomes() {
        try {
            Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
            unsafeField.setAccessible(true);
            Unsafe unsafe = (Unsafe) unsafeField.get(null);

            Class<?> outcomeClass = Class.forName("com.draftoutmc.draftout.match.data.MatchOutcome");
            Field displayField = outcomeClass.getDeclaredField("display");
            long offset = unsafe.objectFieldOffset(displayField);

            Object[] enumConstants = outcomeClass.getEnumConstants();
            if (enumConstants != null) {
                for (Object constant : enumConstants) {
                    Enum<?> e = (Enum<?>) constant;
                    String translated = switch (e.name()) {
                        case "FINISHED" -> "Завершён";
                        case "FORFEITED" -> "Сдался";
                        case "CANCELLED" -> "Отменён";
                        case "DRAW", "DRAW_BY_VOTE" -> "Ничья";
                        default -> null;
                    };
                    if (translated != null) {
                        unsafe.putObject(constant, offset, translated);
                    }
                }
                System.out.println("[RuOut] Successfully patched MatchOutcome hardcoded display values");
            }
        } catch (Throwable t) {
            System.err.println("[RuOut] Note: MatchOutcome not patched (might not be loaded yet): " + t);
        }
    }
}
