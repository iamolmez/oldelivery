package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.*;

public final class CalendarMenu implements Listener {
    private final OlDeliveryPlugin plugin;
    private final Map<UUID, String> editing = new HashMap<>();
    public CalendarMenu(OlDeliveryPlugin plugin) { this.plugin = plugin; }

    public void open(Player player, Delivery delivery) {
        editing.put(player.getUniqueId(), delivery.id);
        Inventory inventory = Bukkit.createInventory(null, 27, plugin.languages().text(player, "calendar-title", "%id%", delivery.id));
        List<String> enabled = plugin.getConfig().getStringList("deliveries." + delivery.id + ".days");
        Locale locale = plugin.languages().language(player).equals("tr") ? Locale.forLanguageTag("tr-TR") : Locale.ENGLISH;
        for (DayOfWeek day : DayOfWeek.values()) {
            boolean active = enabled.isEmpty() || enabled.contains(day.name());
            ItemStack item = new ItemStack(active ? Material.LIME_DYE : Material.GRAY_DYE);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName("§6" + day.getDisplayName(TextStyle.FULL, locale));
            meta.setLore(List.of(plugin.languages().text(player, active ? "day-enabled" : "day-disabled")));
            item.setItemMeta(meta); inventory.setItem(10 + day.getValue() - 1, item);
        }
        inventory.setItem(26, back(player));
        GuiStyle.decorate(inventory,"weekly-calendar",player);
        player.openInventory(inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String id = editing.get(player.getUniqueId());
        if (id == null || !event.getView().getTitle().equals(plugin.languages().text(player, "calendar-title", "%id%", id))) return;
        event.setCancelled(true);
        if (event.getRawSlot() == 26) { Delivery delivery = plugin.deliveries().find(id); if (delivery != null) plugin.editorMenu().open(player, delivery); return; }
        int dayIndex = event.getRawSlot() - 10;
        if (dayIndex < 0 || dayIndex > 6) return;
        DayOfWeek day = DayOfWeek.of(dayIndex + 1);
        String path = "deliveries." + id + ".days";
        List<String> days = new ArrayList<>(plugin.getConfig().getStringList(path));
        if (days.isEmpty()) Arrays.stream(DayOfWeek.values()).map(Enum::name).forEach(days::add);
        if (days.contains(day.name())) days.remove(day.name()); else days.add(day.name());
        plugin.getConfig().set(path, days); plugin.saveConfig();
        Delivery delivery = plugin.deliveries().find(id); if (delivery != null) open(player, delivery);
    }

    private ItemStack back(Player player) { ItemStack item=new ItemStack(Material.ARROW);ItemMeta meta=item.getItemMeta();meta.setDisplayName(plugin.languages().text(player,"editor-back"));item.setItemMeta(meta);return item; }
}
