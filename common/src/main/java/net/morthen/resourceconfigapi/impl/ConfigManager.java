package net.morthen.resourceconfigapi.impl;

import net.minecraft.resources.Identifier;
import net.morthen.resourceconfigapi.ConfigConstants;
import net.morthen.resourceconfigapi.api.ConfigFile;
import net.morthen.resourceconfigapi.api.ConfigRegistry;
import net.morthen.resourceconfigapi.api.annotation.Config;
import net.morthen.resourceconfigapi.impl.platform.ConfigServices;

import java.util.*;

/** Holds the registered configs, use {@link ConfigRegistry} instead. */
public final class ConfigManager {
    private static final Map<Identifier, ConfigFile> CONFIGS = new LinkedHashMap<>();

    // Immutable snapshots that are replaced on every registration. Forge and NeoForge construct mods
    // in parallel, so a reader must never iterate a collection another mod is registering into.
    private static volatile List<ConfigFile> configs = List.of();
    private static volatile List<String> registeredMods = List.of();

    private ConfigManager() {}

    public static synchronized ConfigFile register(Class<?> clazz, String modId) {
        Config config = clazz.getAnnotation(Config.class);
        if (config == null) {
            throw new IllegalArgumentException("Cannot register '" + clazz.getName() + "', it isn't annotated with @Config");
        }

        Identifier id = ModConfigFile.createId(modId, config);
        if (CONFIGS.containsKey(id)) {
            throw new IllegalStateException("A config is already registered as " + id
                    + ", '" + clazz.getName() + "' needs a different fileName");
        }

        ModConfigFile file = new ModConfigFile(clazz, config, modId, ConfigServices.PLATFORM.getConfigDir());
        CONFIGS.put(id, file);
        configs = List.copyOf(CONFIGS.values());
        // derived from the configs, so a mod is only listed once one of its configs was registered successfully
        registeredMods = configs.stream().map(ConfigFile::modId).distinct().toList();
        ConfigConstants.LOGGER.debug("Registered config {}", id);

        return file;
    }

    public static synchronized Optional<ConfigFile> get(Identifier id) {
        return Optional.ofNullable(CONFIGS.get(id));
    }

    /** @return an unmodifiable snapshot of all configs in registration order */
    public static Collection<ConfigFile> getAll() {
        return configs;
    }

    /** @return an unmodifiable snapshot of the mods with at least one config, in the order of their first config */
    public static List<String> getRegisteredMods() {
        return registeredMods;
    }
}
