package com.oldelivery;

import org.bukkit.configuration.ConfigurationSection;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class MonthlyCalendarManager {
    public static final int MAX_ASSIGNMENTS = 2000;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    public record Assignment(String type, String id, String time) {
        public boolean category() { return type.equalsIgnoreCase("CATEGORY"); }
    }
    public record CopyResult(int copied, int conflicts, int invalid) { }
    public enum Conflict { NONE, MISSING_TARGET, DUPLICATE_AUTOMATIC_SCHEDULE }

    private final OlDeliveryPlugin plugin;

    public MonthlyCalendarManager(OlDeliveryPlugin plugin) { this.plugin = plugin; }

    public Assignment assignment(LocalDate date) {
        String base = "monthly-calendar.assignments." + date + ".";
        String type = plugin.getConfig().getString(base + "type", "");
        String id = plugin.getConfig().getString(base + "id", "");
        if (type.isBlank() || id.isBlank()) return null;
        return new Assignment(type, id, plugin.getConfig().getString(base + "time", plugin.gui().string("menus.monthly-calendar.default-time", "18:00")));
    }

    public boolean assign(LocalDate date, String type, String id) {
        if (date == null || !validTarget(type, id) || (assignment(date) == null && assignmentCount() >= MAX_ASSIGNMENTS)) return false;
        String base = "monthly-calendar.assignments." + date + ".";
        plugin.getConfig().set(base + "type", type.toUpperCase(Locale.ROOT));
        plugin.getConfig().set(base + "id", id);
        if (!plugin.getConfig().contains(base + "time")) plugin.getConfig().set(base + "time", plugin.gui().string("menus.monthly-calendar.default-time", "18:00"));
        plugin.saveConfig();
        return true;
    }

    public void setTime(LocalDate date, String value) {
        LocalTime.parse(value, TIME);
        if (assignment(date) == null) throw new IllegalArgumentException("Missing assignment");
        plugin.getConfig().set("monthly-calendar.assignments." + date + ".time", value);
        plugin.saveConfig();
    }

    public void clear(LocalDate date) {
        plugin.getConfig().set("monthly-calendar.assignments." + date, null);
        plugin.saveConfig();
    }

    public void tick() {
        ZonedDateTime now = ZonedDateTime.now(zone()).withSecond(0).withNano(0);
        Assignment value = assignment(now.toLocalDate());
        if (value == null) return;
        try {
            LocalTime time = LocalTime.parse(value.time(), TIME);
            ZonedDateTime scheduled = now.toLocalDate().atTime(time).atZone(now.getZone());
            long late = Duration.between(scheduled, now).toMinutes();
            int catchUp = Math.max(0, Math.min(1440, plugin.getConfig().getInt("scheduler.catch-up-minutes", 30)));
            String slot = now.toLocalDate() + ":" + value.time() + ":" + value.type().toUpperCase(Locale.ROOT) + ":" + value.id();
            if (!ScheduleRules.withinCatchUpWindow(late, catchUp) || slot.equals(plugin.getConfig().getString("monthly-calendar.last-executed-slot", ""))) return;
            plugin.getConfig().set("monthly-calendar.last-executed-slot", slot);
            plugin.saveConfig();
            if (conflict(now.toLocalDate()) != Conflict.NONE) return;
            start(value);
        } catch (RuntimeException exception) {
            plugin.getLogger().warning("Invalid monthly calendar assignment for " + now.toLocalDate() + ": " + exception.getMessage());
        }
    }

    public boolean start(Assignment value) {
        if (value == null || !validTarget(value.type(), value.id())) return false;
        if (value.category()) return plugin.categories().start(value.id()) != null;
        Delivery delivery = plugin.deliveries().find(value.id());
        return delivery != null && !delivery.active
                && plugin.getConfig().getBoolean("deliveries." + delivery.id + ".enabled", true)
                && plugin.deliveries().canStart(delivery) && plugin.deliveries().start(delivery);
    }

    public Conflict conflict(LocalDate date) {
        Assignment value = assignment(date);
        if (value == null) return Conflict.NONE;
        if (!validTarget(value.type(), value.id())) return Conflict.MISSING_TARGET;
        if (value.category()) return plugin.categories().scheduledAt(value.id(), date, value.time())
                ? Conflict.DUPLICATE_AUTOMATIC_SCHEDULE : Conflict.NONE;
        String base = "deliveries." + value.id() + ".";
        boolean sameTime = plugin.getConfig().getStringList(base + "times").contains(value.time());
        var days = plugin.getConfig().getStringList(base + "days");
        boolean sameDay = days.isEmpty() || days.stream().anyMatch(day -> day.equalsIgnoreCase(date.getDayOfWeek().name()));
        return sameTime && sameDay ? Conflict.DUPLICATE_AUTOMATIC_SCHEDULE : Conflict.NONE;
    }

    public CopyResult copyMonth(YearMonth source, YearMonth target) {
        if (source == null || target == null || source.equals(target)) return new CopyResult(0, 0, 0);
        int copied = 0, conflicts = 0, invalid = 0;
        int existing = assignmentCount();
        for (int day = 1; day <= source.lengthOfMonth(); day++) {
            Assignment value = assignment(source.atDay(day));
            if (value == null) continue;
            if (day > target.lengthOfMonth() || !validTarget(value.type(), value.id())) { invalid++; continue; }
            LocalDate targetDate = target.atDay(day);
            if (assignment(targetDate) != null || existing + copied >= MAX_ASSIGNMENTS) { conflicts++; continue; }
            String base = "monthly-calendar.assignments." + targetDate + ".";
            plugin.getConfig().set(base + "type", value.type().toUpperCase(Locale.ROOT));
            plugin.getConfig().set(base + "id", value.id());
            plugin.getConfig().set(base + "time", value.time());
            copied++;
        }
        if (copied > 0) plugin.saveConfig();
        return new CopyResult(copied, conflicts, invalid);
    }

    public LocalDate nextDate(LocalDate from) {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("monthly-calendar.assignments");
        if (section == null) return null;
        return section.getKeys(false).stream().limit(MAX_ASSIGNMENTS).map(key -> {
            try { return LocalDate.parse(key); } catch (RuntimeException ignored) { return null; }
        }).filter(java.util.Objects::nonNull).filter(date -> !date.isBefore(from)).sorted().findFirst().orElse(null);
    }

    private boolean validTarget(String type, String id) {
        if (type == null || id == null) return false;
        if (type.equalsIgnoreCase("CATEGORY")) return plugin.categories().exists(id);
        return type.equalsIgnoreCase("DELIVERY") && plugin.deliveries().find(id) != null;
    }

    private int assignmentCount() {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("monthly-calendar.assignments");
        return section == null ? 0 : section.getKeys(false).size();
    }

    private ZoneId zone() {
        try { return ZoneId.of(plugin.getConfig().getString("timezone", "Europe/Istanbul")); }
        catch (RuntimeException ignored) { return ZoneId.of("Europe/Istanbul"); }
    }
}
