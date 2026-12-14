package com.oldelivery;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.PlayerLeashEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.persistence.PersistentDataType;

public final class NpcListener implements Listener {
    private final OlDeliveryPlugin plugin;
    private final NamespacedKey key;

    public NpcListener(OlDeliveryPlugin plugin) {
        this.plugin = plugin;
        this.key = plugin.npcService().key();
    }

    private boolean isNpc(Entity entity) {
        return entity != null && entity.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    @EventHandler
    public void onInteract(PlayerInteractEntityEvent event) {
        Entity entity = event.getRightClicked();
        if (!isNpc(entity)) return;
        event.setCancelled(true);
        plugin.menu().open(event.getPlayer());
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (isNpc(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler
    public void onBreed(EntityBreedEvent event) {
        if (isNpc(event.getEntity()) || isNpc(event.getMother()) || isNpc(event.getFather())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onTarget(EntityTargetEvent event) {
        if (isNpc(event.getTarget())) event.setCancelled(true);
    }

    @EventHandler
    public void onLeash(PlayerLeashEntityEvent event) {
        if (isNpc(event.getEntity())) event.setCancelled(true);
    }
}
