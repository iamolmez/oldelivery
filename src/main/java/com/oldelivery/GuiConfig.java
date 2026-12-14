package com.oldelivery;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class GuiConfig {
    private static final Map<String,Integer> MENU_SIZES = menuSizes();
    private final OlDeliveryPlugin plugin;
    private final File folder;
    private final File menusFolder;
    private final File legacyFile;
    private final File settingsFile;
    private YamlConfiguration legacy;
    private YamlConfiguration settings;
    private final Map<String,YamlConfiguration> menus = new LinkedHashMap<>();

    public GuiConfig(OlDeliveryPlugin plugin) {
        this.plugin = plugin;
        folder = new File(plugin.getDataFolder(), "gui");
        menusFolder = new File(folder, "menus");
        if (!menusFolder.exists() && !menusFolder.mkdirs()) plugin.getLogger().warning("GUI menu folder could not be created.");
        legacyFile = new File(folder, "gui.yml");
        File oldRoot = new File(plugin.getDataFolder(), "gui.yml");
        if (!legacyFile.exists() && oldRoot.exists()) try { java.nio.file.Files.move(oldRoot.toPath(), legacyFile.toPath()); }
        catch (Exception exception) { plugin.getLogger().warning("Old gui.yml could not be moved: " + exception.getMessage()); }
        legacy = YamlConfiguration.loadConfiguration(legacyFile);
        mergeBundledDefaults(legacy, legacyFile);
        settingsFile = new File(folder, "settings.yml");
        settings = YamlConfiguration.loadConfiguration(settingsFile);
        settings.addDefault("gui-version", 3);
        settings.addDefault("decoration.enabled", true);
        settings.addDefault("decoration.background", legacy.getString("global.background", "BLACK_STAINED_GLASS_PANE"));
        settings.addDefault("decoration.toolbar", legacy.getString("global.toolbar", "GRAY_STAINED_GLASS_PANE"));
        settings.options().copyDefaults(true);
        save(settings, settingsFile);
        for (Map.Entry<String,Integer> entry : MENU_SIZES.entrySet()) loadMenu(entry.getKey(), entry.getValue());
    }

    public void reload() {
        legacy = YamlConfiguration.loadConfiguration(legacyFile);
        settings = YamlConfiguration.loadConfiguration(settingsFile);
        settings.addDefault("gui-version", 3);
        settings.addDefault("decoration.enabled", true);
        settings.addDefault("decoration.background", legacy.getString("global.background", "BLACK_STAINED_GLASS_PANE"));
        settings.addDefault("decoration.toolbar", legacy.getString("global.toolbar", "GRAY_STAINED_GLASS_PANE"));
        settings.options().copyDefaults(true);
        save(settings,settingsFile);
        menus.clear();
        for (Map.Entry<String,Integer> entry : MENU_SIZES.entrySet()) loadMenu(entry.getKey(), entry.getValue());
    }

    private void mergeBundledDefaults(YamlConfiguration target, File targetFile) {
        try (var stream = plugin.getResource("gui.yml")) {
            if (stream == null) return;
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
            target.setDefaults(defaults); target.options().copyDefaults(true); target.save(targetFile);
        } catch (Exception exception) { plugin.getLogger().warning("Legacy GUI defaults could not be merged: " + exception.getMessage()); }
    }

    private void loadMenu(String id, int fallbackSize) {
        File file = new File(menusFolder, id + ".yml");
        YamlConfiguration menu = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection old = legacy.getConfigurationSection("menus." + id);
        menu.addDefault("menu-version", 1);
        menu.addDefault("title", old == null ? "" : old.getString("title", ""));
        menu.addDefault("title-tr", "");
        menu.addDefault("title-en", "");
        menu.addDefault("size", old == null ? fallbackSize : old.getInt("size", fallbackSize));
        menu.addDefault("decoration.enabled", true);
        menu.addDefault("decoration.background", "");
        menu.addDefault("decoration.toolbar", "");
        menu.addDefault("slot-overrides", new LinkedHashMap<>());
        if (old != null) {
            ConfigurationSection slots = old.getConfigurationSection("slots");
            if (slots != null) for (String key : slots.getKeys(false)) menu.addDefault("items." + key + ".slot", slots.getInt(key));
            ConfigurationSection icons = old.getConfigurationSection("icons");
            if (icons != null) for (String key : icons.getKeys(false)) menu.addDefault("items." + key + ".material", icons.getString(key));
            for (String key : old.getKeys(false)) if (!List.of("title","size","slots","icons").contains(key)) menu.addDefault("settings." + key, old.get(key));
        }
        if (id.equals("category-delivery-picker") || id.equals("delivery-list") || id.equals("town-delivery-list")) {
            menu.addDefault("templates.delivery.material", "");
            menu.addDefault("templates.delivery.amount", 1);
            menu.addDefault("templates.delivery.glow", false);
            menu.addDefault("templates.delivery.display-name", "");
            menu.addDefault("templates.delivery.display-name-tr", "");
            menu.addDefault("templates.delivery.display-name-en", "");
            menu.addDefault("templates.delivery.lore", List.of());
            menu.addDefault("templates.delivery.lore-tr", List.of());
            menu.addDefault("templates.delivery.lore-en", List.of());
        }
        if(id.equals("delivery-details")){
            menu.addDefault("templates.requirement.material","");
            menu.addDefault("templates.requirement.amount",1);
            menu.addDefault("templates.requirement.glow",false);
            menu.addDefault("templates.requirement.display-name","");
            menu.addDefault("templates.requirement.display-name-tr","");
            menu.addDefault("templates.requirement.display-name-en","");
            menu.addDefault("templates.requirement.lore",List.of());
            menu.addDefault("templates.requirement.lore-tr",List.of());
            menu.addDefault("templates.requirement.lore-en",List.of());
        }
        menu.options().copyDefaults(true);
        menu.options().setHeader(List.of(
                "OlDelivery menu: " + id,
                "Supported item options: slot, material, amount, glow, display-name, display-name-tr, display-name-en, lore, lore-tr, lore-en.",
                "Use slot-overrides.<slot> for visual changes to dynamically generated or legacy menu items.",
                "Actions are fixed by OlDelivery for security; YAML cannot execute arbitrary commands."
        ));
        save(menu, file);
        menus.put(id, menu);
    }

    private void save(YamlConfiguration config, File file) {
        try { config.save(file); }
        catch (Exception exception) { plugin.getLogger().warning(file.getName() + " could not be saved: " + exception.getMessage()); }
    }

    public Material material(String path, Material fallback) {
        if (path.startsWith("global.")) return validMaterial(settings.getString("decoration." + path.substring(7)), fallback);
        String[] parts = path.split("\\.");
        if (parts.length >= 4 && parts[0].equals("menus") && parts[2].equals("icons"))
            return validMaterial(menu(parts[1]).getString("items." + join(parts,3) + ".material", legacy.getString(path, fallback.name())), fallback);
        return validMaterial(legacy.getString(path, fallback.name()), fallback);
    }

    public int slot(String path, int fallback, int size) {
        String[] parts = path.split("\\.");
        int value;
        if (parts.length >= 4 && parts[0].equals("menus") && parts[2].equals("slots"))
            value = menu(parts[1]).getInt("items." + join(parts,3) + ".slot", legacy.getInt(path, fallback));
        else if (parts.length >= 3 && parts[0].equals("menus")) value = menu(parts[1]).getInt("settings." + join(parts,2), legacy.getInt(path, fallback));
        else value = legacy.getInt(path, fallback);
        return value >= 0 && value < size ? value : Math.max(0, Math.min(size - 1, fallback));
    }

    public int size(String menu, int fallback) {
        int value = menu(menu).getInt("size", fallback);
        value = Math.max(fallback, Math.min(54, value));
        return value - value % 9;
    }

    public String title(String menu, String fallback) { return title(menu, null, fallback); }
    public String title(String menu, Player player, String fallback) {
        YamlConfiguration config = menu(menu);
        String language = player == null ? "" : plugin.languages().language(player);
        String localized = language.isBlank() ? "" : config.getString("title-" + language, "");
        String raw = localized == null || localized.isBlank() ? config.getString("title", "") : localized;
        return raw == null || raw.isBlank() ? fallback : color(raw);
    }

    public String string(String path, String fallback) {
        String[] parts = path.split("\\.");
        if (parts.length >= 3 && parts[0].equals("menus")) return menu(parts[1]).getString("settings." + join(parts,2), legacy.getString(path, fallback));
        return legacy.getString(path, fallback);
    }

    public Material background(String menu) {
        String raw = menu(menu).getString("decoration.background", "");
        return validMaterial(raw == null || raw.isBlank() ? settings.getString("decoration.background") : raw, Material.BLACK_STAINED_GLASS_PANE);
    }

    public Material toolbar(String menu) {
        String raw = menu(menu).getString("decoration.toolbar", "");
        return validMaterial(raw == null || raw.isBlank() ? settings.getString("decoration.toolbar") : raw, Material.GRAY_STAINED_GLASS_PANE);
    }

    public boolean decoration(String menu) { return settings.getBoolean("decoration.enabled", true) && menu(menu).getBoolean("decoration.enabled", true); }

    public void styleItems(String menuId, Inventory inventory, Player player) {
        YamlConfiguration menu = menu(menuId);
        ConfigurationSection items = menu.getConfigurationSection("items");
        if (items != null) for (String key : items.getKeys(false)) {
            ConfigurationSection section = items.getConfigurationSection(key);
            if (section == null || !section.contains("slot")) continue;
            int slot = section.getInt("slot", -1);
            if (slot >= 0 && slot < inventory.getSize()) apply(section, inventory.getItem(slot), player);
        }
        ConfigurationSection overrides = menu.getConfigurationSection("slot-overrides");
        if (overrides != null) for (String rawSlot : overrides.getKeys(false)) try {
            int slot = Integer.parseInt(rawSlot); ConfigurationSection section = overrides.getConfigurationSection(rawSlot);
            if (section != null && slot >= 0 && slot < inventory.getSize()) apply(section, inventory.getItem(slot), player);
        } catch (NumberFormatException ignored) { }
    }

    public ItemStack styleTemplate(String menuId, String template, ItemStack item, Player player) {
        apply(menu(menuId).getConfigurationSection("templates." + template), item, player);
        return item;
    }

    private void apply(ConfigurationSection section, ItemStack item, Player player) {
        if (section == null || item == null || item.getType().isAir()) return;
        item.setType(validMaterial(section.getString("material", item.getType().name()), item.getType()));
        item.setAmount(Math.max(1, Math.min(item.getMaxStackSize(), section.getInt("amount", item.getAmount()))));
        ItemMeta meta = item.getItemMeta();
        if (section.contains("custom-model-data")) meta.setCustomModelData(Math.max(0, section.getInt("custom-model-data")));
        if (section.contains("unbreakable")) meta.setUnbreakable(section.getBoolean("unbreakable"));
        for (String rawFlag : section.getStringList("item-flags")) try { meta.addItemFlags(ItemFlag.valueOf(rawFlag.toUpperCase(Locale.ROOT))); }
        catch (IllegalArgumentException ignored) { }
        ConfigurationSection enchantments = section.getConfigurationSection("enchantments");
        if (enchantments != null) for (String raw : enchantments.getKeys(false)) {
            NamespacedKey key = NamespacedKey.fromString(raw.toLowerCase(Locale.ROOT).contains(":") ? raw.toLowerCase(Locale.ROOT) : "minecraft:" + raw.toLowerCase(Locale.ROOT));
            var enchantment = key == null ? null : Registry.ENCHANTMENT.get(key);
            if (enchantment != null) meta.addEnchant(enchantment, Math.max(1, Math.min(255, enchantments.getInt(raw,1))), true);
        }
        String language = player == null ? "en" : plugin.languages().language(player);
        String name = localizedString(section, "display-name", language);
        if (name != null && !name.isBlank()) meta.setDisplayName(replaceBuiltins(color(name), meta.hasDisplayName() ? meta.getDisplayName() : "", player));
        List<String> lore = localizedList(section, "lore", language);
        if (section.getBoolean("clear-lore", false)) meta.setLore(List.of());
        else if (lore != null) {
            List<String> changed = new ArrayList<>();
            String original = meta.hasLore() ? String.join("\n", meta.getLore()) : "";
            for (String line : lore) changed.add(replaceBuiltins(color(line), original, player));
            meta.setLore(changed);
        }
        item.setItemMeta(meta);
        if (section.getBoolean("glow", false)) GuiStyle.glow(item);
    }

    private String localizedString(ConfigurationSection section, String key, String language) {
        String localized = section.getString(key + "-" + language);
        return localized == null || localized.isBlank() ? section.getString(key) : localized;
    }

    private List<String> localizedList(ConfigurationSection section, String key, String language) {
        List<String> value = section.contains(key + "-" + language) ? section.getStringList(key + "-" + language)
                : section.contains(key) ? section.getStringList(key) : null;
        return value == null || value.isEmpty() ? null : value;
    }

    private String replaceBuiltins(String value, String original, Player player) {
        return value.replace("%original%", original).replace("%player%", player == null ? "" : player.getName());
    }

    private YamlConfiguration menu(String id) {
        YamlConfiguration found = menus.get(id);
        if (found != null) return found;
        loadMenu(id, 54);
        return menus.get(id);
    }

    private Material validMaterial(String raw, Material fallback) {
        Material value = raw == null ? null : Material.matchMaterial(raw);
        return value == null || value.isAir() ? fallback : value;
    }

    private String color(String value) { return ChatColor.translateAlternateColorCodes('&', value); }
    private static String join(String[] parts, int start) { return String.join(".", java.util.Arrays.copyOfRange(parts,start,parts.length)); }

    private static Map<String,Integer> menuSizes() {
        Map<String,Integer> result = new LinkedHashMap<>();
        result.put("admin-dashboard",36); result.put("delivery-list",54); result.put("town-delivery-list",54); result.put("delivery-details",54); result.put("admin-deliveries",54);
        result.put("delivery-editor",54); result.put("settings",45); result.put("features",36); result.put("creation",27); result.put("confirmation",27);
        result.put("weekly-calendar",27); result.put("templates",54); result.put("rewards",54); result.put("requirements",54); result.put("leaderboard",54);
        result.put("history",54); result.put("town-leaderboard",54); result.put("delivery-leaderboard",54); result.put("audit",54); result.put("town-settings",27);
        result.put("period-presets",45); result.put("contribution-rewards",45); result.put("season",45); result.put("competition",45);
        result.put("categories",54); result.put("category-editor",54); result.put("category-delivery-picker",54); result.put("monthly-calendar",54); result.put("calendar-picker",54);
        result.put("npc-menu",45);
        return result;
    }
}
