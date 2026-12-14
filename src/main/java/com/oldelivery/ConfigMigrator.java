package com.oldelivery;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class ConfigMigrator {
    private ConfigMigrator() { }
    public static void migrate(OlDeliveryPlugin plugin) {
        try (var stream = plugin.getResource("config.yml")) {
            if (stream == null) return;
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
            plugin.getConfig().setDefaults(defaults); plugin.getConfig().options().copyDefaults(true);
            plugin.getConfig().set("config-version", defaults.getInt("config-version", 2)); plugin.saveConfig();
        } catch (Exception exception) { plugin.getLogger().warning("Config guncellenemedi: " + exception.getMessage()); }
    }
}
