package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class NpcMenu implements Listener {
    private static final Villager.Profession[] PROFESSIONS = {
            Villager.Profession.NONE, Villager.Profession.LIBRARIAN, Villager.Profession.CLERIC, Villager.Profession.FARMER,
            Villager.Profession.ARMORER, Villager.Profession.BUTCHER, Villager.Profession.CARTOGRAPHER, Villager.Profession.FISHERMAN,
            Villager.Profession.FLETCHER, Villager.Profession.LEATHERWORKER, Villager.Profession.MASON, Villager.Profession.NITWIT,
            Villager.Profession.SHEPHERD, Villager.Profession.TOOLSMITH, Villager.Profession.WEAPONSMITH
    };

    private enum Input { NPC_NAME, LOOK_RADIUS }

    private final OlDeliveryPlugin plugin;
    private final Map<UUID, Input> inputs = new HashMap<>();

    public NpcMenu(OlDeliveryPlugin plugin) { this.plugin = plugin; }

    public void open(Player player) {
        Inventory inventory = Bukkit.createInventory(null, plugin.gui().size("npc-menu", 45),
                plugin.gui().title("npc-menu", player, plugin.languages().text(player, "npc-menu-title")));
        inventory.setItem(10, nameItem(player));
        inventory.setItem(11, professionItem(player));
        inventory.setItem(12, toggleItem(player, "npc.show-name", true, "npc-menu-show-name"));
        inventory.setItem(13, toggleItem(player, "npc.adult", true, "npc-menu-adult"));
        inventory.setItem(14, toggleItem(player, "npc.silent", true, "npc-menu-silent"));
        inventory.setItem(15, toggleItem(player, "npc.collidable", false, "npc-menu-collidable"));
        inventory.setItem(16, toggleItem(player, "npc.glowing", false, "npc-menu-glowing"));
        inventory.setItem(19, toggleItem(player, "npc.gravity", true, "npc-menu-gravity"));
        inventory.setItem(20, toggleItem(player, "npc.look-at-players", true, "npc-menu-look-at-players"));
        inventory.setItem(22, lookRadiusItem(player));
        inventory.setItem(24, placeItem(player));
        inventory.setItem(25, removeItem(player));
        inventory.setItem(40, backItem(player));
        GuiStyle.decorate(inventory, "npc-menu", player);
        player.openInventory(inventory);
    }

    private ItemStack toggleItem(Player player, String path, boolean defaultValue, String labelKey) {
        boolean enabled = plugin.getConfig().getBoolean(path, defaultValue);
        ItemStack item = new ItemStack(enabled ? Material.LIME_DYE : Material.GRAY_DYE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(plugin.languages().text(player, labelKey));
        meta.setLore(List.of(
                plugin.languages().text(player, enabled ? "feature-enabled" : "feature-disabled"),
                plugin.languages().text(player, "settings-toggle")));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack nameItem(Player player) {
        ItemStack item = new ItemStack(Material.NAME_TAG);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(plugin.languages().text(player, "settings-npc-name"));
        meta.setLore(List.of(
                plugin.languages().text(player, "npc-menu-current", "%value%", plugin.getConfig().getString("npc.name", "&6Delivery")),
                plugin.languages().text(player, "settings-click-chat")));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack professionItem(Player player) {
        ItemStack item = new ItemStack(Material.VILLAGER_SPAWN_EGG);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(plugin.languages().text(player, "npc-menu-profession"));
        meta.setLore(List.of(
                plugin.languages().text(player, "npc-menu-current", "%value%", currentProfession()),
                plugin.languages().text(player, "editor-task-type-click")));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack lookRadiusItem(Player player) {
        ItemStack item = new ItemStack(Material.CLOCK);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(plugin.languages().text(player, "npc-menu-look-radius"));
        meta.setLore(List.of(
                plugin.languages().text(player, "npc-menu-current", "%value%", String.valueOf(plugin.getConfig().getDouble("npc.look-radius", 8))),
                plugin.languages().text(player, "settings-click-chat")));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack placeItem(Player player) {
        ItemStack item = new ItemStack(Material.LIME_CONCRETE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(plugin.languages().text(player, "admin-set-npc"));
        meta.setLore(List.of(plugin.languages().text(player, "admin-set-npc-lore")));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack removeItem(Player player) {
        ItemStack item = new ItemStack(Material.RED_CONCRETE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(plugin.languages().text(player, "npc-menu-remove"));
        meta.setLore(List.of(plugin.languages().text(player, "npc-menu-remove-lore")));
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack backItem(Player player) {
        ItemStack item = new ItemStack(Material.ARROW);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(plugin.languages().text(player, "editor-back"));
        item.setItemMeta(meta);
        return item;
    }

    private String currentProfession() {
        return plugin.getConfig().getString("npc.profession", "NONE");
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!event.getView().getTitle().equals(plugin.gui().title("npc-menu", player, plugin.languages().text(player, "npc-menu-title")))) return;
        event.setCancelled(true);
        switch (event.getRawSlot()) {
            case 40 -> plugin.dashboard().open(player);
            case 10 -> request(player, Input.NPC_NAME, "input-npc-name");
            case 11 -> cycleProfession(player);
            case 12 -> toggle(player, "npc.show-name", true);
            case 13 -> toggle(player, "npc.adult", true);
            case 14 -> toggle(player, "npc.silent", true);
            case 15 -> toggle(player, "npc.collidable", false);
            case 16 -> toggle(player, "npc.glowing", false);
            case 19 -> toggle(player, "npc.gravity", true);
            case 20 -> toggle(player, "npc.look-at-players", true);
            case 22 -> request(player, Input.LOOK_RADIUS, "input-npc-look-radius");
            case 24 -> plugin.confirmations().npc(player);
            case 25 -> plugin.confirmations().removeNpc(player);
        }
    }

    private void toggle(Player player, String path, boolean defaultValue) {
        plugin.getConfig().set(path, !plugin.getConfig().getBoolean(path, defaultValue));
        plugin.saveConfig();
        plugin.npcService().applySettings();
        open(player);
    }

    private void cycleProfession(Player player) {
        String current = plugin.getConfig().getString("npc.profession", "NONE");
        int index = 0;
        for (int i = 0; i < PROFESSIONS.length; i++) {
            if (PROFESSIONS[i].name().equalsIgnoreCase(current)) { index = i; break; }
        }
        Villager.Profession next = PROFESSIONS[(index + 1) % PROFESSIONS.length];
        plugin.getConfig().set("npc.profession", next.name());
        plugin.saveConfig();
        plugin.npcService().applySettings();
        open(player);
    }

    private void request(Player player, Input input, String message) {
        inputs.put(player.getUniqueId(), input);
        player.closeInventory();
        plugin.languages().send(player, message);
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
        if (value.equalsIgnoreCase("iptal") || value.equalsIgnoreCase("cancel")) {
            plugin.languages().send(player, "input-cancelled");
            open(player);
            return;
        }
        try {
            switch (input) {
                case NPC_NAME -> plugin.getConfig().set("npc.name", value);
                case LOOK_RADIUS -> {
                    double radius = Double.parseDouble(value.replace(',', '.'));
                    if (radius < 0) throw new IllegalArgumentException();
                    plugin.getConfig().set("npc.look-radius", radius);
                }
            }
            plugin.saveConfig();
            plugin.npcService().applySettings();
            plugin.languages().send(player, "input-saved");
        } catch (Exception ignored) { plugin.languages().send(player, "input-invalid"); }
        open(player);
    }
}
