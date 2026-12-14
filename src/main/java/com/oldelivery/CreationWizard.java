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

import java.util.*;

public final class CreationWizard implements Listener {
    private final OlDeliveryPlugin plugin; private final Map<UUID, Delivery.Type> selections = new HashMap<>();
    public CreationWizard(OlDeliveryPlugin plugin) { this.plugin = plugin; }
    public void open(Player player) {
        Delivery.Type selected = selections.getOrDefault(player.getUniqueId(), Delivery.Type.SHARED);
        Inventory inventory = Bukkit.createInventory(null, plugin.gui().size("creation",27), plugin.gui().title("creation",player,plugin.languages().text(player, "create-title")));
        inventory.setItem(4, item(Material.PAPER, plugin.languages().text(player, "create-select-type"), List.of()));
        inventory.setItem(11, type(player, Delivery.Type.SHARED, Material.ENDER_CHEST, selected));
        inventory.setItem(13, type(player, Delivery.Type.PERSONAL, Material.PLAYER_HEAD, selected));
        inventory.setItem(15, type(player, Delivery.Type.TOWN, plugin.towny().available() ? Material.BELL : Material.BARRIER, selected));
        inventory.setItem(22, item(Material.LIME_CONCRETE, plugin.languages().text(player, "create-confirm"), List.of(plugin.languages().text(player, "create-confirm-lore"))));
        inventory.setItem(26, item(Material.RED_CONCRETE, plugin.languages().text(player, "create-cancel"), List.of()));
        GuiStyle.decorate(inventory,"creation",player); player.openInventory(inventory);
    }
    private ItemStack type(Player player, Delivery.Type type, Material icon, Delivery.Type selected) {
        String key=type==Delivery.Type.SHARED?"type-shared":type==Delivery.Type.PERSONAL?"type-personal":"type-town";
        ItemStack item=item(icon,"§6"+plugin.languages().text(player,key),type==selected?List.of(plugin.languages().text(player,"selected")):List.of());if(type==selected)GuiStyle.glow(item);return item;
    }
    private ItemStack item(Material material,String name,List<String> lore){ItemStack item=new ItemStack(material);ItemMeta meta=item.getItemMeta();meta.setDisplayName(name);meta.setLore(lore);item.setItemMeta(meta);return item;}
    @EventHandler public void click(InventoryClickEvent event) {
        if(!(event.getWhoClicked() instanceof Player player)||!event.getView().getTitle().equals(plugin.gui().title("creation",player,plugin.languages().text(player,"create-title"))))return;event.setCancelled(true);
        if(event.getRawSlot()==11)selections.put(player.getUniqueId(),Delivery.Type.SHARED);
        else if(event.getRawSlot()==13)selections.put(player.getUniqueId(),Delivery.Type.PERSONAL);
        else if(event.getRawSlot()==15&&plugin.towny().available())selections.put(player.getUniqueId(),Delivery.Type.TOWN);
        else if(event.getRawSlot()==26){plugin.dashboard().open(player);return;}
        else if(event.getRawSlot()==22){
            ItemStack held=player.getInventory().getItemInMainHand();
            Delivery delivery=held.getType().isAir()?plugin.deliveries().createEmpty():plugin.deliveries().create(held.getType(),held.getAmount());delivery.type=selections.getOrDefault(player.getUniqueId(),Delivery.Type.SHARED);
            plugin.getConfig().set("deliveries."+delivery.id+".type",delivery.type.name());
            if(!held.getType().isAir()){plugin.getConfig().set("deliveries."+delivery.id+".requirement-items."+held.getType().name(),held.clone());plugin.getConfig().set("deliveries."+delivery.id+".contribution-points."+held.getType().name(),1);ItemStack template=held.clone();template.setAmount(1);delivery.requirementItems.put(held.getType(),template);}
            plugin.saveConfig();plugin.audit().log(player,"create "+delivery.id+" type="+delivery.type);plugin.editorMenu().open(player,delivery);return;
        } else return; open(player);
    }
}
