package com.oldelivery;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class LanguageService {
    private final OlDeliveryPlugin plugin;
    private final Map<String, Map<String, String>> messages = new HashMap<>();

    public LanguageService(OlDeliveryPlugin plugin) {
        this.plugin = plugin;
        load("tr");
        load("en");
    }

    private void load(String language) {
        var folder = new java.io.File(plugin.getDataFolder(), "lang");
        if (!folder.exists()) folder.mkdirs();
        var file = new java.io.File(folder, "messages_" + language + ".yml");
        var legacy = new java.io.File(plugin.getDataFolder(), "messages_" + language + ".yml");
        if (!file.exists() && legacy.exists()) {
            try { java.nio.file.Files.move(legacy.toPath(), file.toPath()); }
            catch (java.io.IOException exception) { plugin.getLogger().warning("Eski dil dosyasi tasinamadi: " + exception.getMessage()); }
        }
        var config = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file);
        Map<String, String> values = new HashMap<>();
        try (var stream = plugin.getResource("messages_" + language + ".yml")) {
            if (stream != null) {
                var defaults = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                        new InputStreamReader(stream, StandardCharsets.UTF_8));
                for (String key : defaults.getKeys(true)) if (defaults.isString(key)) {
                    String defaultValue = defaults.getString(key, key);
                    values.put(key, defaultValue);
                    if (!config.isSet(key) || key.equals(config.getString(key))) config.set(key, defaultValue);
                }
                config.save(file);
            }
        } catch (java.io.IOException exception) {
            plugin.getLogger().warning("Dil dosyasi guncellenemedi: " + exception.getMessage());
        }
        for (String key : config.getKeys(true)) if (config.isString(key)) {
            String current = config.getString(key, key);
            String migrated = DurationMessageMigration.migrate(current);
            if (!java.util.Objects.equals(current, migrated)) config.set(key, migrated);
        }
        try { config.save(file); }
        catch (java.io.IOException exception) { plugin.getLogger().warning("Dil dosyasi sure metinleri guncellenemedi: " + exception.getMessage()); }
        for (String key : config.getKeys(true)) if (config.isString(key)) {
            String value = config.getString(key, key);
            if (!key.equals(value)) values.put(key, value);
        }
        messages.put(language, values);
    }

    public String language(CommandSender sender) {
        if (sender instanceof Player player && plugin.getConfig().getString("language-mode", "client").equalsIgnoreCase("client")) {
            return player.locale().getLanguage().equalsIgnoreCase("tr") ? "tr" : "en";
        }
        String value = plugin.getConfig().getString("default-language", "en");
        return value.equalsIgnoreCase("tr") ? "tr" : "en";
    }

    public String text(CommandSender sender, String key, String... replacements) {
        String raw = messages.get(language(sender)).getOrDefault(key, key);
        for (int i = 0; i + 1 < replacements.length; i += 2) raw = raw.replace(replacements[i], replacements[i + 1]);
        return ChatColor.translateAlternateColorCodes('&', raw);
    }

    public void send(CommandSender sender, String key, String... replacements) {
        sender.sendMessage(text(sender, "prefix") + text(sender, key, replacements));
    }
}
