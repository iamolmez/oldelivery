package com.oldelivery;

import org.bukkit.configuration.ConfigurationSection;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CategoryManager {
    public static final int MAX_CATEGORIES = 128;
    public static final int MAX_ENTRIES = 256;
    public static final int MAX_WEIGHT = 1_000_000;
    public static final int MAX_TIMES = 16;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final OlDeliveryPlugin plugin;

    public CategoryManager(OlDeliveryPlugin plugin) { this.plugin = plugin; }

    public List<String> ids() {
        ConfigurationSection root = plugin.getConfig().getConfigurationSection("categories");
        return root == null ? List.of() : new ArrayList<>(root.getKeys(false)).stream().limit(MAX_CATEGORIES).toList();
    }

    public boolean exists(String id) { return validId(id) && plugin.getConfig().isConfigurationSection("categories." + id); }

    public Map<String, Integer> entries(String id) {
        Map<String, Integer> result = new LinkedHashMap<>();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("categories." + id + ".entries");
        if (section != null) section.getKeys(false).stream().limit(MAX_ENTRIES).forEach(delivery ->
                result.put(delivery, Math.min(MAX_WEIGHT, Math.max(0, section.getInt(delivery)))));
        return result;
    }

    public Map<String, Integer> eligibleEntries(String id) {
        Map<String, Integer> eligible = new LinkedHashMap<>();
        entries(id).forEach((deliveryId, weight) -> {
            Delivery delivery = plugin.deliveries().find(deliveryId);
            if (weight > 0 && delivery != null && !delivery.active
                    && plugin.getConfig().getBoolean("deliveries." + deliveryId + ".enabled", true)
                    && plugin.deliveries().canStart(delivery)) eligible.put(deliveryId, weight);
        });
        return eligible;
    }

    public double chance(String categoryId, String deliveryId) {
        Map<String, Integer> weights = eligibleEntries(categoryId);
        if (repeatProtection(categoryId) && weights.size() > 1) weights.remove(lastSelected(categoryId));
        long total = weights.values().stream().mapToLong(Integer::longValue).sum();
        return total <= 0 ? 0.0 : weights.getOrDefault(deliveryId, 0) * 100.0 / total;
    }

    public String lastSelected(String id) { return plugin.getConfig().getString("categories." + id + ".last-selected", ""); }
    public boolean repeatProtection(String id) { return plugin.getConfig().getBoolean("categories." + id + ".avoid-immediate-repeat", true); }

    public boolean create(String id) {
        if (!validId(id) || exists(id) || ids().size() >= MAX_CATEGORIES) return false;
        String base = "categories." + id + ".";
        plugin.getConfig().set(base + "enabled", true);
        plugin.getConfig().set(base + "avoid-immediate-repeat", true);
        plugin.getConfig().set(base + "entries", new LinkedHashMap<>());
        plugin.getConfig().set(base + "schedule.mode", "WEEKLY");
        plugin.getConfig().set(base + "schedule.times", List.of("18:00"));
        plugin.getConfig().set(base + "schedule.weekdays", List.of());
        plugin.getConfig().set(base + "schedule.month-days", List.of());
        plugin.saveConfig();
        return true;
    }

    public void delete(String id) { if (validId(id)) { plugin.getConfig().set("categories." + id, null); plugin.saveConfig(); } }

    public Delivery start(String id) {
        if (!exists(id) || !plugin.getConfig().getBoolean("categories." + id + ".enabled", true)) return null;
        Map<String, Integer> eligible = eligibleEntries(id);
        if (repeatProtection(id) && eligible.size() > 1) eligible.remove(lastSelected(id));
        String selected = WeightedSelector.select(eligible);
        if (selected == null) return null;
        Delivery delivery = plugin.deliveries().find(selected);
        if (delivery == null || !plugin.deliveries().start(delivery)) return null;
        plugin.getConfig().set("categories." + id + ".last-selected", selected);
        plugin.saveConfig();
        return delivery;
    }

    public void tick() {
        ZonedDateTime now = ZonedDateTime.now(zone()).withSecond(0).withNano(0);
        int catchUp = Math.max(0, Math.min(1440, plugin.getConfig().getInt("scheduler.catch-up-minutes", 30)));
        for (String id : ids()) {
            if (!plugin.getConfig().getBoolean("categories." + id + ".enabled", true) || !scheduleMatches(id, now.toLocalDate())) continue;
            List<String> configuredTimes = plugin.getConfig().getStringList("categories." + id + ".schedule.times").stream().distinct().limit(MAX_TIMES).toList();
            for (String configured : configuredTimes) {
                try {
                    LocalTime time = LocalTime.parse(configured, TIME);
                    ZonedDateTime scheduled = now.toLocalDate().atTime(time).atZone(now.getZone());
                    long late = Duration.between(scheduled, now).toMinutes();
                    String slot = now.toLocalDate() + ":" + configured;
                    String statePath = "categories." + id + ".last-executed-slot";
                    if (!ScheduleRules.withinCatchUpWindow(late, catchUp) || slot.equals(plugin.getConfig().getString(statePath, ""))) continue;
                    plugin.getConfig().set(statePath, slot);
                    plugin.saveConfig();
                    start(id);
                } catch (RuntimeException exception) {
                    plugin.getLogger().warning("Invalid category schedule for '" + id + "': " + configured);
                }
            }
        }
    }

    public boolean scheduledAt(String id, LocalDate date, String configuredTime) {
        if (!exists(id) || !plugin.getConfig().getBoolean("categories." + id + ".enabled", true)) return false;
        if (!plugin.getConfig().getStringList("categories." + id + ".schedule.times").contains(configuredTime)) return false;
        return scheduleMatches(id, date);
    }

    private boolean scheduleMatches(String id, LocalDate date) {
        String base = "categories." + id + ".schedule.";
        String mode = plugin.getConfig().getString(base + "mode", "WEEKLY").toUpperCase(Locale.ROOT);
        if (mode.equals("MONTHLY")) return plugin.getConfig().getIntegerList(base + "month-days").contains(date.getDayOfMonth());
        return plugin.getConfig().getStringList(base + "weekdays").stream().anyMatch(day -> day.equalsIgnoreCase(date.getDayOfWeek().name()));
    }

    private ZoneId zone() {
        try { return ZoneId.of(plugin.getConfig().getString("timezone", "Europe/Istanbul")); }
        catch (RuntimeException ignored) { return ZoneId.of("Europe/Istanbul"); }
    }

    public static boolean validId(String value) { return value != null && value.matches("[A-Za-z0-9_-]{1,48}"); }
}
