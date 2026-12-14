package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.HashMap;

public final class FeatureMenu implements Listener {
    private final OlDeliveryPlugin plugin;
    private final Map<Integer, String> features = new LinkedHashMap<>();
    private final Map<UUID, Input> inputs = new HashMap<>();
    private enum Input { EMERGENCY_CHANCE, EMERGENCY_DURATION, STREAK_BONUS, CONTRIBUTION_MULTIPLIER }

    public FeatureMenu(OlDeliveryPlugin plugin) {
        this.plugin = plugin;
        features.put(10, "bossbar"); features.put(11, "leaderboards"); features.put(12, "history");
        features.put(13, "random-rewards"); features.put(14, "contribution-rewards");
        features.put(15, "weekly-streaks"); features.put(16, "emergency-deliveries");
        features.put(20, "vault-economy"); features.put(24, "placeholderapi");
        features.put(22, "towny-deliveries");
        features.put(28, "sounds-particles"); features.put(29, "actionbar");
        features.put(30, "join-notifications"); features.put(32, "town-contract-notifications");
        features.put(33, "player-history");
    }

    public void open(Player player) {
        Inventory inventory = Bukkit.createInventory(null, plugin.gui().size("features",36), plugin.gui().title("features",player,plugin.languages().text(player, "features-title")));
        for (var entry : features.entrySet()) {
            boolean enabled = plugin.feature(entry.getValue());
            ItemStack item = new ItemStack(enabled ? Material.LIME_DYE : Material.GRAY_DYE);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName("§6" + plugin.languages().text(player, "feature-" + entry.getValue()));
            java.util.ArrayList<String> lore = new java.util.ArrayList<>();
            lore.add(plugin.languages().text(player, enabled ? "feature-enabled" : "feature-disabled"));
            lore.add(plugin.languages().text(player, "feature-left-toggle"));
            if (entry.getValue().equals("emergency-deliveries") || entry.getValue().equals("weekly-streaks") || entry.getValue().equals("contribution-rewards"))
                lore.add(plugin.languages().text(player, "feature-right-config"));
            if (entry.getValue().equals("emergency-deliveries")) lore.add(plugin.languages().text(player, "feature-shift-right-config"));
            meta.setLore(lore);
            item.setItemMeta(meta);
            inventory.setItem(entry.getKey(), item);
        }
        inventory.setItem(31, back(player));
        GuiStyle.decorate(inventory,"features",player);
        player.openInventory(inventory);
    }

    private ItemStack back(Player player) {
        ItemStack item = new ItemStack(Material.ARROW);
        ItemMeta meta = item.getItemMeta(); meta.setDisplayName(plugin.languages().text(player, "editor-back")); item.setItemMeta(meta); return item;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!event.getView().getTitle().equals(plugin.gui().title("features",player,plugin.languages().text(player, "features-title")))) return;
        event.setCancelled(true);
        if (event.getRawSlot() == 31) { plugin.settingsMenu().open(player); return; }
        String key = features.get(event.getRawSlot());
        if (key == null) return;
        if (event.isRightClick()) {
            if (key.equals("towny-deliveries")) { plugin.townSettings().open(player); return; }
            if (key.equals("emergency-deliveries")) request(player, event.isShiftClick() ? Input.EMERGENCY_DURATION : Input.EMERGENCY_CHANCE,
                    event.isShiftClick() ? "input-emergency-duration" : "input-emergency-chance");
            else if (key.equals("weekly-streaks")) request(player, Input.STREAK_BONUS, "input-streak-bonus");
            else if (key.equals("contribution-rewards")) request(player, Input.CONTRIBUTION_MULTIPLIER, "input-contribution-multiplier");
            return;
        }
        plugin.getConfig().set("features." + key, !plugin.feature(key));
        plugin.saveConfig();
        plugin.refreshIntegrations();
        open(player);
    }

    private void request(Player player, Input input, String message) {
        inputs.put(player.getUniqueId(), input); player.closeInventory(); plugin.languages().send(player, message);
    }

    @SuppressWarnings("deprecation")
    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        Input input = inputs.remove(event.getPlayer().getUniqueId());
        if (input == null) return;
        event.setCancelled(true);
        Bukkit.getScheduler().runTask(plugin, () -> apply(event.getPlayer(), input, event.getMessage().trim()));
    }

    private void apply(Player player, Input input, String value) {
        if (value.equalsIgnoreCase("iptal") || value.equalsIgnoreCase("cancel")) { plugin.languages().send(player, "input-cancelled"); open(player); return; }
        try {
            double number = Double.parseDouble(value.replace(',', '.'));
            switch (input) {
                case EMERGENCY_CHANCE -> { if (number < 0 || number > 100) throw new IllegalArgumentException(); plugin.getConfig().set("emergency.chance-per-minute", number / 100.0); }
                case EMERGENCY_DURATION -> plugin.getConfig().set("emergency.duration-minutes", Math.max(1, (long) number));
                case STREAK_BONUS -> plugin.getConfig().set("weekly-streak.bonus-xp-per-step", Math.max(0, (int) number));
                case CONTRIBUTION_MULTIPLIER -> plugin.getConfig().set("contribution-rewards.bonus-xp-multiplier", Math.max(0, number));
            }
            plugin.saveConfig(); plugin.languages().send(player, "input-saved");
        } catch (Exception ignored) { plugin.languages().send(player, "input-invalid"); }
        open(player);
    }
}
