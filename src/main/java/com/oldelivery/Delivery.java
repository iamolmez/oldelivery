package com.oldelivery;

import org.bukkit.Material;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class Delivery {
    public enum Type { SHARED, PERSONAL, TOWN }

    public final String id;
    public Type type;
    public final Map<Material, Integer> requirements;
    public final Map<Material, Integer> sharedProgress = new LinkedHashMap<>();
    public final Map<UUID, Map<Material, Integer>> personalProgress = new LinkedHashMap<>();
    public final Map<UUID, Integer> contributions = new LinkedHashMap<>();
    public final Set<UUID> completedPlayers = new LinkedHashSet<>();
    public final Map<UUID, Map<UUID, Integer>> groupContributions = new LinkedHashMap<>();
    public final Set<UUID> acceptedGroups = new LinkedHashSet<>();
    public UUID winningTown;
    public final Map<Material, org.bukkit.inventory.ItemStack> requirementItems = new LinkedHashMap<>();
    public final Map<UUID, Map<Material, Integer>> scaledRequirements = new LinkedHashMap<>();
    public Instant endsAt;
    public Instant startedAt;
    public boolean active;
    public boolean emergency;
    public boolean testMode;
    public long seasonNumber;

    public Delivery(String id, Type type, Map<Material, Integer> requirements) {
        this.id = id;
        this.type = type;
        this.requirements = requirements;
        requirements.keySet().forEach(material -> sharedProgress.put(material, 0));
    }

    public Map<Material, Integer> progress(UUID player) {
        if (type == Type.SHARED) return sharedProgress;
        return personalProgress.computeIfAbsent(player, ignored -> {
            Map<Material, Integer> map = new LinkedHashMap<>();
            requirements.keySet().forEach(material -> map.put(material, 0));
            return map;
        });
    }

    public boolean complete(UUID player) {
        Map<Material, Integer> progress = progress(player);
        return requirements.entrySet().stream().allMatch(e -> progress.getOrDefault(e.getKey(), 0) >= e.getValue());
    }

    public boolean completedBy(UUID player) { return completedPlayers.contains(player); }
}
