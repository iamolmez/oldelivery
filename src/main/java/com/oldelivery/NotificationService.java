package com.oldelivery;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

public final class NotificationService {
    private final OlDeliveryPlugin plugin;
    public NotificationService(OlDeliveryPlugin plugin) { this.plugin = plugin; }

    public void notifyActiveOnJoin(Player player) {
        if (!plugin.feature("join-notifications")) return;
        List<Delivery> active = plugin.deliveries().active(player);
        if (active.isEmpty()) return;
        plugin.languages().send(player, "notification-active-header");
        for (Delivery delivery : active) {
            String typeKey = delivery.type == Delivery.Type.SHARED ? "type-shared" : delivery.type == Delivery.Type.PERSONAL ? "type-personal" : "type-town";
            player.sendMessage(plugin.languages().text(player, "notification-active-line", "%name%", plugin.deliveries().displayName(delivery, player), "%type%", plugin.languages().text(player, typeKey), "%minutes%", plugin.deliveries().durationText(delivery,player)));
        }
        String actionbar = plugin.languages().text(player, "notification-active-actionbar", "%amount%", Integer.toString(active.size()));
        player.sendActionBar(Component.text(ChatColor.stripColor(actionbar)));
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.8f, 1.2f);
    }

    public void notifyTownContract(Player mayor, Delivery delivery, TownyIntegration.TownRef town) {
        if (!plugin.feature("town-contract-notifications") || town == null) return;
        for (Player online : Bukkit.getOnlinePlayers()) {
            TownyIntegration.TownRef memberTown = plugin.towny().town(online);
            if (memberTown == null || !memberTown.id().equals(town.id())) continue;
            plugin.languages().send(online, "notification-town-contract", "%mayor%", mayor.getName(), "%town%", town.name(), "%name%", plugin.deliveries().displayName(delivery, online));
            online.playSound(online.getLocation(), Sound.BLOCK_BELL_USE, 1f, 1.1f);
        }
    }
}
