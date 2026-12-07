package net.morthen.resourceconfigapi.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.locale.Language;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.morthen.resourceconfigapi.ConfigConstants;
import net.morthen.resourceconfigapi.api.ConfigFile;
import net.morthen.resourceconfigapi.api.ConfigOption;
import net.morthen.resourceconfigapi.api.ConfigRegistry;
import net.morthen.resourceconfigapi.impl.platform.ConfigServices;

import java.util.*;

/**
 * Logs the translation keys that are missing in {@code en_us} after every resource reload, only in the
 * development environment. The keys of each mod are printed as json with a value made from the key,
 * so they can be copied into {@code assets/<modId>/lang/en_us.json}.
 * <p>
 * Required are the labels of the config files, their categories and their options, the screen shows
 * the raw key otherwise. The tooltips of the config files and options and the names of enum constants
 * are optional, the screen works without them, so they are logged in a second block.
 */
public class TranslationCheck implements ResourceManagerReloadListener {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        if (!ConfigServices.PLATFORM.isDevelopmentEnvironment()) return;

        // loaded here instead of using the active language, so the check doesn't depend on the selected
        // language or on the language manager being reloaded before this listener
        Language language = ClientLanguage.loadFrom(manager, List.of(Language.DEFAULT), false);

        for (String modId : ConfigRegistry.getRegisteredMods()) {
            List<String> required = new ArrayList<>();
            List<String> optional = new ArrayList<>();
            collectKeys(modId, required, optional);

            JsonObject missingRequired = missing(language, required);
            JsonObject missingOptional = missing(language, optional);

            if (!missingRequired.isEmpty()) {
                ConfigConstants.LOGGER.warn("Mod {} is missing {} required config translations in {}, add them to assets/{}/lang/{}.json:\n{}",
                        modId, missingRequired.size(), Language.DEFAULT, modId, Language.DEFAULT, GSON.toJson(missingRequired));
            }
            if (!missingOptional.isEmpty()) {
                ConfigConstants.LOGGER.info("Mod {} is missing {} optional config translations (tooltips and enum values) in {}, they can be added to assets/{}/lang/{}.json:\n{}",
                        modId, missingOptional.size(), Language.DEFAULT, modId, Language.DEFAULT, GSON.toJson(missingOptional));
            }
        }
    }

    /** Collects the keys in the order the screen shows them, options can share a key. */
    private static void collectKeys(String modId, List<String> required, List<String> optional) {
        for (ConfigFile config : ConfigRegistry.getConfigs(modId)) {
            required.add(config.labelKey());
            optional.add(config.tooltipKey());
            for (String category : config.categories()) {
                required.add(config.categoryLabelKey(category));
            }
            for (ConfigOption<?> option : config.options()) {
                required.add(option.labelKey());
                optional.add(option.tooltipKey());
                if (option.type().isEnum()) {
                    for (Object constant : option.type().getEnumConstants()) {
                        optional.add(option.valueKey((Enum<?>) constant));
                    }
                }
            }
        }
    }

    /** The keys the language doesn't have, each with a placeholder value. */
    private static JsonObject missing(Language language, List<String> keys) {
        JsonObject missing = new JsonObject();
        for (String key : keys) {
            if (!language.has(key) && !missing.has(key)) missing.addProperty(key, placeholder(key));
        }
        return missing;
    }

    /**
     * Readable name from the part of the key before {@code .label} or {@code .tooltip},
     * {@code config.mod.file.maxHeight.label} becomes "Max Height". The keys of enum constants end
     * with the name of the constant, {@code config.mod.file.corner.value.top_left} becomes "Top Left".
     */
    private static String placeholder(String key) {
        boolean suffixed = key.endsWith(".label") || key.endsWith(".tooltip");
        String name = suffixed ? key.substring(0, key.lastIndexOf('.')) : key;
        name = name.substring(name.lastIndexOf('.') + 1);

        StringBuilder result = new StringBuilder();
        for (String word : name.split("[_-]|(?<=[a-z0-9])(?=[A-Z])")) {
            if (word.isEmpty()) continue;
            if (!result.isEmpty()) result.append(' ');
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return result.toString();
    }
}
