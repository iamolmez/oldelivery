package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;

import java.util.Collection;
import java.util.Locale;

/**
 * Owns the single delivery NPC: spawning, relocation, renaming and removal.
 *
 * <p>All cleanup scans every loaded world (not just the target one) and force-loads
 * the relevant chunks, so old NPCs left behind by relocations, world changes or
 * crashes are always found and removed. Exactly one NPC can exist at any time.</p>
 */
public final class NpcService {
    private final OlDeliveryPlugin plugin;
    private final NamespacedKey key;
    private Villager npc;
    private int lookTask = -1;

    public NpcService(OlDeliveryPlugin plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "delivery_npc");
    }

    /** Test-only constructor: the core routines below do not touch the plugin or Bukkit statics. */
    NpcService(NamespacedKey key) {
        this.plugin = null;
        this.key = key;
    }

    public NamespacedKey key() { return key; }

    /** Spawns (or re-spawns) the configured NPC, first removing any leftover NPCs. */
    public void spawn() {
        String worldName = plugin.getConfig().getString("npc.world", "");
        if (worldName.isBlank()) return;
        World world = Bukkit.getWorld(worldName);
        if (world == null) return;
        double x = plugin.getConfig().getDouble("npc.x");
        double y = plugin.getConfig().getDouble("npc.y");
        double z = plugin.getConfig().getDouble("npc.z");
        float yaw = (float) plugin.getConfig().getDouble("npc.yaw");
        float pitch = (float) plugin.getConfig().getDouble("npc.pitch");
        Villager villager = respawnAt(world, Bukkit.getWorlds(), x, y, z, yaw, pitch);
        villager.setPersistent(true);              // saved to the world and never despawns
        villager.setAI(false);                     // stands still instead of wandering
        villager.setInvulnerable(true);            // cannot be damaged or killed
        villager.setCanPickupItems(false);         // cannot pick up dropped items
        villager.setAgeLock(true);                 // can never grow, age or breed
        applySettings();
    }

    /**
     * Core routine that enforces the "exactly one NPC" invariant: the chunk at the target
     * location is loaded first (so NPCs saved in unloaded chunks are found), every tagged
     * NPC across all given worlds is removed, and exactly one new tagged NPC is spawned.
     * Package-private so the unit test can drive it without a live Bukkit server.
     */
    Villager respawnAt(World world, Collection<? extends World> worlds, double x, double y, double z, float yaw, float pitch) {
        loadChunk(world, x, z);
        removeAll(worlds);
        Villager villager = (Villager) world.spawnEntity(new Location(world, x, y, z, yaw, pitch), EntityType.VILLAGER);
        villager.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        npc = villager;
        return villager;
    }

    /**
     * Re-applies every configurable NPC setting to the live NPC without respawning it.
     * Used by the in-game NPC menu so changes take effect immediately.
     */
    public void applySettings() {
        Villager villager = npc;
        if (villager == null || !villager.isValid()) { spawn(); return; }
        villager.setSilent(plugin.getConfig().getBoolean("npc.silent", true));
        villager.setCollidable(plugin.getConfig().getBoolean("npc.collidable", false));
        villager.setGravity(plugin.getConfig().getBoolean("npc.gravity", true));
        villager.setGlowing(plugin.getConfig().getBoolean("npc.glowing", false));
        if (plugin.getConfig().getBoolean("npc.adult", true)) villager.setAdult(); else villager.setBaby();
        applyProfession(villager);
        applyName(villager);
        refreshLookTask();
    }

    /** Stops background work and removes the NPC unless remove-on-disable is disabled. */
    public void shutdown() {
        stopLookTask();
        if (plugin.getConfig().getBoolean("npc.remove-on-disable", true)) remove();
    }

    /** Removes the NPC and clears its placement from the config. */
    public void removeConfigured() {
        remove();
        plugin.getConfig().set("npc.world", "");
        plugin.getConfig().set("npc.x", 0.0);
        plugin.getConfig().set("npc.y", 0.0);
        plugin.getConfig().set("npc.z", 0.0);
        plugin.getConfig().set("npc.yaw", 0.0);
        plugin.getConfig().set("npc.pitch", 0.0);
        plugin.saveConfig();
    }

    /** Removes the NPC entirely, including the one stored in the configured chunk. */
    public void remove() {
        String worldName = plugin.getConfig().getString("npc.world", "");
        if (!worldName.isBlank()) {
            World world = Bukkit.getWorld(worldName);
            if (world != null) {
                loadChunk(world, plugin.getConfig().getDouble("npc.x"), plugin.getConfig().getDouble("npc.z"));
            }
        }
        removeAll();
    }

    /** Removes every entity tagged as the delivery NPC across all loaded worlds. */
    public void removeAll() {
        removeAll(Bukkit.getWorlds());
    }

    /** Removes every tagged NPC across the given worlds. Package-private core for tests. */
    void removeAll(Collection<? extends World> worlds) {
        for (World world : worlds) {
            for (Entity entity : world.getEntities()) {
                if (entity.getPersistentDataContainer().has(key, PersistentDataType.BYTE)) {
                    entity.remove();
                }
            }
        }
        npc = null;
        stopLookTask();
    }

    /** Moves the NPC to the given location and persists it. */
    public void setLocation(Location location) {
        // Force-load the old location first so the previous NPC is removed even if its chunk is unloaded.
        String oldWorldName = plugin.getConfig().getString("npc.world", "");
        if (!oldWorldName.isBlank()) {
            World oldWorld = Bukkit.getWorld(oldWorldName);
            if (oldWorld != null) {
                loadChunk(oldWorld, plugin.getConfig().getDouble("npc.x"), plugin.getConfig().getDouble("npc.z"));
            }
        }
        plugin.getConfig().set("npc.world", location.getWorld().getName());
        plugin.getConfig().set("npc.x", location.getX());
        plugin.getConfig().set("npc.y", location.getY());
        plugin.getConfig().set("npc.z", location.getZ());
        plugin.getConfig().set("npc.yaw", (double) location.getYaw());
        plugin.getConfig().set("npc.pitch", (double) location.getPitch());
        plugin.saveConfig();
        spawn();
    }

    private void refreshLookTask() {
        stopLookTask();
        if (!plugin.getConfig().getBoolean("npc.look-at-players", true)) return;
        lookTask = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, this::lookAtPlayers, 10L, 10L);
    }

    private void stopLookTask() {
        if (lookTask != -1) {
            Bukkit.getScheduler().cancelTask(lookTask);
            lookTask = -1;
        }
    }

    /** Slowly turns the NPC head toward the nearest player inside the configured radius. */
    private void lookAtPlayers() {
        Villager villager = npc;
        if (villager == null || !villager.isValid()) return;
        double radius = plugin.getConfig().getDouble("npc.look-radius", 8);
        if (radius <= 0) return;
        double radiusSquared = radius * radius;
        Player nearest = null;
        double best = Double.MAX_VALUE;
        Location npcLocation = villager.getLocation();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.getWorld().equals(villager.getWorld())) continue;
            double distanceSquared = player.getLocation().distanceSquared(npcLocation);
            if (distanceSquared <= radiusSquared && distanceSquared < best) {
                best = distanceSquared;
                nearest = player;
            }
        }
        Location target = nearest == null ? configuredFacing(npcLocation) : lookRotation(npcLocation, nearest.getLocation());
        float yawDifference = Math.abs(target.getYaw() - villager.getLocation().getYaw());
        if (yawDifference > 180.0f) yawDifference = 360.0f - yawDifference;
        float pitchDifference = Math.abs(target.getPitch() - villager.getLocation().getPitch());
        if (yawDifference > 1.0f || pitchDifference > 1.0f) {
            villager.setRotation(target.getYaw(), target.getPitch());
        }
    }

    private Location configuredFacing(Location current) {
        Location target = current.clone();
        target.setYaw((float) plugin.getConfig().getDouble("npc.yaw"));
        target.setPitch((float) plugin.getConfig().getDouble("npc.pitch"));
        return target;
    }

    private static Location lookRotation(Location from, Location to) {
        Location target = from.clone();
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        double dy = (to.getY() + 1.0) - (from.getY() + 1.0);
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        target.setYaw((float) Math.toDegrees(Math.atan2(-dx, dz)));
        target.setPitch((float) Math.toDegrees(-Math.atan2(dy, Math.max(horizontal, 1.0E-4))));
        return target;
    }

    private void loadChunk(World world, double x, double z) {
        world.getChunkAt(((int) Math.floor(x)) >> 4, ((int) Math.floor(z)) >> 4);
    }

    private void applyName(Villager villager) {
        villager.setCustomName(colorize(plugin.getConfig().getString("npc.name", "&6Delivery")));
        villager.setCustomNameVisible(plugin.getConfig().getBoolean("npc.show-name", true));
    }

    private void applyProfession(Villager villager) {
        String value = plugin.getConfig().getString("npc.profession", "NONE");
        if (value == null || value.isBlank()) return;
        try {
            villager.setProfession(Villager.Profession.valueOf(value.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ignored) {
            plugin.getLogger().warning("Unknown npc.profession '" + value + "' in config.yml; keeping the current profession.");
        }
    }

    private static String colorize(String value) {
        return ChatColor.translateAlternateColorCodes('&', value);
    }
}
