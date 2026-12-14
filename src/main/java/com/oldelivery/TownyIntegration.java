package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class TownyIntegration {
    private final OlDeliveryPlugin plugin;
    public TownyIntegration(OlDeliveryPlugin plugin) { this.plugin = plugin; }

    public boolean available() { return plugin.feature("towny-deliveries") && Bukkit.getPluginManager().getPlugin("Towny") != null; }

    public TownRef town(Player player) {
        if (!available()) return null;
        try {
            Class<?> apiClass = Class.forName("com.palmergames.bukkit.towny.TownyAPI");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            Object town = apiClass.getMethod("getTown", Player.class).invoke(api, player);
            if (town == null) return null;
            Method nameMethod = town.getClass().getMethod("getName");
            String name = String.valueOf(nameMethod.invoke(town));
            UUID uuid;
            try { uuid = (UUID) town.getClass().getMethod("getUUID").invoke(town); }
            catch (ReflectiveOperationException ignored) { uuid = UUID.nameUUIDFromBytes(("towny:" + name).getBytes(StandardCharsets.UTF_8)); }
            return new TownRef(uuid, name);
        } catch (ReflectiveOperationException exception) {
            plugin.getLogger().warning("Towny API okunamadi: " + exception.getMessage());
            return null;
        }
    }

    public boolean canManage(Player player) {
        if (!plugin.getConfig().getBoolean("towny.mayor-only-contracts", true)) return true;
        try {
            Class<?> apiClass = Class.forName("com.palmergames.bukkit.towny.TownyAPI"); Object api = apiClass.getMethod("getInstance").invoke(null);
            Object resident = apiClass.getMethod("getResident", Player.class).invoke(api, player); if (resident == null) return false;
            try { if ((boolean) resident.getClass().getMethod("isMayor").invoke(resident)) return true; } catch (ReflectiveOperationException ignored) { }
            Object ranks = resident.getClass().getMethod("getTownRanks").invoke(resident);
            return ranks instanceof java.util.Collection<?> collection && collection.stream().map(String::valueOf).anyMatch(rank -> rank.equalsIgnoreCase("assistant"));
        } catch (ReflectiveOperationException ignored) { return player.hasPermission("oldelivery.town.manage"); }
    }

    public boolean isMayor(Player player) {
        try {
            Class<?> apiClass = Class.forName("com.palmergames.bukkit.towny.TownyAPI"); Object api = apiClass.getMethod("getInstance").invoke(null);
            Object town = apiClass.getMethod("getTown", Player.class).invoke(api, player); if (town == null) return false;
            Object mayor = town.getClass().getMethod("getMayor").invoke(town); if (mayor == null) return false;
            try { return player.getUniqueId().equals(mayor.getClass().getMethod("getUUID").invoke(mayor)); }
            catch (ReflectiveOperationException ignored) { return player.getName().equalsIgnoreCase(String.valueOf(mayor.getClass().getMethod("getName").invoke(mayor))); }
        } catch (ReflectiveOperationException ignored) { return false; }
    }

    public int residentCount(Player player) {
        try {
            Class<?> apiClass = Class.forName("com.palmergames.bukkit.towny.TownyAPI"); Object api = apiClass.getMethod("getInstance").invoke(null);
            Object town = apiClass.getMethod("getTown", Player.class).invoke(api, player); if (town == null) return 0;
            Object residents = town.getClass().getMethod("getResidents").invoke(town);
            return residents instanceof java.util.Collection<?> collection ? collection.size() : 0;
        } catch (ReflectiveOperationException ignored) { return 0; }
    }

    public boolean deposit(Player member, double amount) {
        if (amount <= 0) return false;
        try {
            Class<?> apiClass = Class.forName("com.palmergames.bukkit.towny.TownyAPI"); Object api = apiClass.getMethod("getInstance").invoke(null);
            Object town = apiClass.getMethod("getTown", Player.class).invoke(api, member); if (town == null) return false;
            Object account = town.getClass().getMethod("getAccount").invoke(town);
            account.getClass().getMethod("deposit", double.class, String.class).invoke(account, amount, "OlDelivery reward"); return true;
        } catch (ReflectiveOperationException exception) { plugin.getLogger().warning("Town bank odulu verilemedi: " + exception.getMessage()); return false; }
    }

    public record TownRef(UUID id, String name) { }
}
