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

import java.time.ZoneId;
import java.util.*;

public final class SettingsMenu implements Listener {
    private enum Input { TIMEZONE, ANNOUNCEMENTS }
    private final OlDeliveryPlugin plugin;
    private final Map<UUID, Input> inputs = new HashMap<>();

    public SettingsMenu(OlDeliveryPlugin plugin) { this.plugin = plugin; }

    public void open(Player player) {
        Inventory inventory = Bukkit.createInventory(null, plugin.gui().size("settings",45), plugin.gui().title("settings",player,plugin.languages().text(player, "settings-title")));
        inventory.setItem(10, item(Material.CLOCK, plugin.languages().text(player, "settings-timezone"),
                List.of("§f" + plugin.getConfig().getString("timezone"), plugin.languages().text(player, "settings-click-chat"))));
        inventory.setItem(12, item(Material.PLAYER_HEAD, plugin.languages().text(player, "settings-default-language"),
                List.of("§f" + plugin.getConfig().getString("default-language", "en").toUpperCase(Locale.ROOT), plugin.languages().text(player, "settings-toggle"))));
        String modeKey = plugin.getConfig().getString("language-mode", "client").equalsIgnoreCase("client") ? "mode-client" : "mode-default";
        inventory.setItem(14, item(Material.NAME_TAG, plugin.languages().text(player, "settings-language-mode"),
                List.of("§f" + plugin.languages().text(player, modeKey), plugin.languages().text(player, "settings-toggle"))));
        inventory.setItem(16, item(Material.BELL, plugin.languages().text(player, "settings-announcements"),
                List.of("§f" + plugin.getConfig().getIntegerList("announce-before-minutes"), plugin.languages().text(player, "settings-click-chat"))));
        inventory.setItem(22, item(Material.VILLAGER_SPAWN_EGG, plugin.languages().text(player, "dashboard-npc"),
                List.of(plugin.languages().text(player, "dashboard-click"))));
        inventory.setItem(24, item(Material.NETHER_STAR, plugin.languages().text(player, "features-open"), List.of(plugin.languages().text(player, "settings-toggle"))));
        CommandLanguageMode commandLanguage=CommandLanguageMode.parse(plugin.getConfig().getString("command-language","AUTO"));
        inventory.setItem(30,item(Material.COMMAND_BLOCK,plugin.languages().text(player,"settings-command-language"),
                List.of("§f"+plugin.languages().text(player,"command-language-"+commandLanguage.name().toLowerCase(Locale.ROOT)),plugin.languages().text(player,"settings-toggle"))));
        inventory.setItem(32, item(Material.GOLDEN_HELMET, plugin.languages().text(player,"period-rewards-open"),List.of(plugin.languages().text(player,"settings-toggle"))));
        inventory.setItem(40, item(Material.ARROW, plugin.languages().text(player, "editor-back"), List.of()));
        GuiStyle.decorate(inventory,"settings",player);
        player.openInventory(inventory);
    }

    private ItemStack item(Material material, String name, List<String> lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
        stack.setItemMeta(meta);
        return stack;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!event.getView().getTitle().equals(plugin.gui().title("settings",player,plugin.languages().text(player, "settings-title")))) return;
        event.setCancelled(true);
        switch (event.getRawSlot()) {
            case 10 -> request(player, Input.TIMEZONE, "input-timezone");
            case 12 -> {
                String current = plugin.getConfig().getString("default-language", "en");
                plugin.getConfig().set("default-language", current.equalsIgnoreCase("tr") ? "en" : "tr");
                saveAndOpen(player);
            }
            case 14 -> {
                String current = plugin.getConfig().getString("language-mode", "client");
                plugin.getConfig().set("language-mode", current.equalsIgnoreCase("client") ? "default" : "client");
                saveAndOpen(player);
            }
            case 16 -> request(player, Input.ANNOUNCEMENTS, "input-announcements");
            case 22 -> plugin.npcMenu().open(player);
            case 24 -> plugin.featureMenu().open(player);
            case 30 -> {
                CommandLanguageMode current=CommandLanguageMode.parse(plugin.getConfig().getString("command-language","AUTO"));
                plugin.getConfig().set("command-language",current.next().name());
                saveAndOpen(player);
            }
            case 32 -> plugin.contributionPeriodMenu().open(player);
            case 40 -> plugin.dashboard().open(player);
        }
    }

    private void request(Player player, Input input, String message) {
        inputs.put(player.getUniqueId(), input);
        player.closeInventory();
        plugin.languages().send(player, message);
    }

    private void saveAndOpen(Player player) {
        plugin.saveConfig();
        open(player);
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
        if (value.equalsIgnoreCase("cancel") || value.equalsIgnoreCase("iptal")) {
            plugin.languages().send(player, "input-cancelled");
            open(player);
            return;
        }
        try {
            switch (input) {
                case TIMEZONE -> { ZoneId.of(value); plugin.getConfig().set("timezone", value); plugin.deliveries().setZone(value); }
                case ANNOUNCEMENTS -> {
                    List<Integer> minutes = Arrays.stream(value.split(",")).map(String::trim).map(Integer::parseInt)
                            .filter(number -> number > 0).distinct().sorted(Comparator.reverseOrder()).toList();
                    if (minutes.isEmpty()) throw new IllegalArgumentException();
                    plugin.getConfig().set("announce-before-minutes", minutes);
                }
            }
            plugin.saveConfig();
            plugin.languages().send(player, "input-saved");
        } catch (Exception ignored) { plugin.languages().send(player, "input-invalid"); }
        open(player);
    }
}
