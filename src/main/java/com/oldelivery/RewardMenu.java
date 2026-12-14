package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

public final class RewardMenu implements Listener {
    private final OlDeliveryPlugin plugin;
    private final NamespacedKey typeKey, indexKey;
    private final Map<UUID, String> editing = new HashMap<>();
    public RewardMenu(OlDeliveryPlugin plugin) {
        this.plugin = plugin; typeKey = new NamespacedKey(plugin, "reward_type"); indexKey = new NamespacedKey(plugin, "reward_index");
    }

    public void open(Player player, Delivery delivery) {
        editing.put(player.getUniqueId(), delivery.id);
        Inventory inventory = Bukkit.createInventory(null, plugin.gui().size("rewards",54), plugin.gui().title("rewards",player,plugin.languages().text(player, "reward-manager-title", "%id%", delivery.id)).replace("%id%",delivery.id));
        String base = "deliveries." + delivery.id + ".rewards."; int slot = 0;
        List<?> items = plugin.getConfig().getList(base + "items", List.of());
        for (int i = 0; i < items.size() && slot < 18; i++) if (items.get(i) instanceof ItemStack item) inventory.setItem(slot++, tagged(item.clone(), "items", i, player));
        List<Map<?, ?>> random = plugin.getConfig().getMapList(base + "random-items");
        slot = 18;
        for (int i = 0; i < random.size() && slot < 36; i++) if (random.get(i).get("item") instanceof ItemStack item) inventory.setItem(slot++, tagged(item.clone(), "random-items", i, player));
        List<String> commands = plugin.getConfig().getStringList(base + "commands"); slot = 36;
        for (int i = 0; i < commands.size() && slot < 53; i++) {
            if (slot == 49) slot++;
            ItemStack paper = new ItemStack(Material.PAPER); ItemMeta meta = paper.getItemMeta(); meta.setDisplayName("§d/" + commands.get(i)); paper.setItemMeta(meta);
            inventory.setItem(slot++, tagged(paper, "commands", i, player));
        }
        ItemStack back = new ItemStack(Material.ARROW); ItemMeta backMeta=back.getItemMeta();backMeta.setDisplayName(plugin.languages().text(player,"editor-back"));back.setItemMeta(backMeta);inventory.setItem(49,back);
        GuiStyle.decorate(inventory,"rewards",player);
        player.openInventory(inventory);
    }

    private ItemStack tagged(ItemStack item, String type, int index, Player player) {
        ItemMeta meta = item.getItemMeta(); List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        lore.add(plugin.languages().text(player, "click-remove")); meta.setLore(lore);
        meta.getPersistentDataContainer().set(typeKey, PersistentDataType.STRING, type);
        meta.getPersistentDataContainer().set(indexKey, PersistentDataType.INTEGER, index); item.setItemMeta(meta); return item;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String id = editing.get(player.getUniqueId());
        if (id == null || !event.getView().getTitle().equals(plugin.gui().title("rewards",player,plugin.languages().text(player, "reward-manager-title", "%id%", id)).replace("%id%",id))) return;
        event.setCancelled(true); if (event.getCurrentItem() == null) return;
        if (event.getRawSlot() == 49) { Delivery delivery=plugin.deliveries().find(id);if(delivery!=null)plugin.editorMenu().open(player,delivery);return; }
        ItemMeta meta = event.getCurrentItem().getItemMeta(); String type = meta.getPersistentDataContainer().get(typeKey, PersistentDataType.STRING);
        Integer index = meta.getPersistentDataContainer().get(indexKey, PersistentDataType.INTEGER); if (type == null || index == null) return;
        String path = "deliveries." + id + ".rewards." + type;
        List<?> source = type.equals("commands") ? plugin.getConfig().getStringList(path) : type.equals("random-items") ? plugin.getConfig().getMapList(path) : plugin.getConfig().getList(path, List.of());
        List<Object> values = new ArrayList<>(source); if (index < 0 || index >= values.size()) return; values.remove((int) index);
        plugin.getConfig().set(path, values); plugin.saveConfig(); plugin.languages().send(player, "reward-removed");
        plugin.audit().log(player, "remove-reward " + id + " " + type + "#" + index);
        Delivery delivery = plugin.deliveries().find(id); if (delivery != null) open(player, delivery);
    }
}
