package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Map;

public final class TemplateMenu implements Listener {
    private final OlDeliveryPlugin plugin;
    private final NamespacedKey key;
    public TemplateMenu(OlDeliveryPlugin plugin) { this.plugin = plugin; key = new NamespacedKey(plugin, "template_id"); }

    public void save(Delivery delivery) {
        ConfigurationSection source = plugin.getConfig().getConfigurationSection("deliveries." + delivery.id);
        if (source == null) return;
        plugin.getConfig().set("templates." + delivery.id, source.getValues(false)); plugin.saveConfig();
    }

    public void open(Player player) {
        Inventory inventory = Bukkit.createInventory(null, plugin.gui().size("templates",54), plugin.gui().title("templates",player,plugin.languages().text(player, "templates-open")));
        ConfigurationSection templates = plugin.getConfig().getConfigurationSection("templates");
        if (templates != null) {
            int slot = 0;
            for (String id : templates.getKeys(false)) {
                if (slot >= 45) break;
                ItemStack item = new ItemStack(Material.KNOWLEDGE_BOOK); ItemMeta meta = item.getItemMeta();
                meta.setDisplayName("§d" + id); meta.setLore(List.of(plugin.languages().text(player, "template-create")));
                meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, id); item.setItemMeta(meta); inventory.setItem(slot++, item);
            }
        }
        ItemStack back=new ItemStack(Material.ARROW);ItemMeta backMeta=back.getItemMeta();backMeta.setDisplayName(plugin.languages().text(player,"dashboard-back"));back.setItemMeta(backMeta);inventory.setItem(49,back);
        GuiStyle.decorate(inventory,"templates",player);
        player.openInventory(inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!event.getView().getTitle().equals(plugin.gui().title("templates",player,plugin.languages().text(player, "templates-open")))) return;
        event.setCancelled(true);
        if(event.getRawSlot()==49){plugin.dashboard().open(player);return;}
        if (event.getCurrentItem() == null) return;
        String id = event.getCurrentItem().getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
        ConfigurationSection section = id == null ? null : plugin.getConfig().getConfigurationSection("templates." + id);
        if (section == null) return;
        Delivery created = plugin.deliveries().createFromTemplate(id, section.getValues(false));
        plugin.languages().send(player, "admin-created", "%id%", created.id); plugin.editorMenu().open(player, created);
    }
}
