package com.oldelivery;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandSendEvent;

public final class LocalizedCommandListener implements Listener {
    private final OlDeliveryPlugin plugin;

    public LocalizedCommandListener(OlDeliveryPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onCommandsSent(PlayerCommandSendEvent event) {
        boolean turkish = plugin.languages().language(event.getPlayer()).equals("tr");
        if (turkish) {
            event.getCommands().removeIf(command -> command.equalsIgnoreCase("delivery")
                    || command.equalsIgnoreCase("oldelivery:delivery"));
        } else {
            event.getCommands().removeIf(command -> command.equalsIgnoreCase("teslimat")
                    || command.equalsIgnoreCase("oldelivery:teslimat"));
        }
    }
}
