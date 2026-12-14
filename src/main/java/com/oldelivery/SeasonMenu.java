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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SeasonMenu implements Listener {
    private final OlDeliveryPlugin plugin;private final Map<UUID,String> editing=new HashMap<>();
    public SeasonMenu(OlDeliveryPlugin plugin){this.plugin=plugin;}
    public void open(Player player,Delivery delivery){
        editing.put(player.getUniqueId(),delivery.id);String base="deliveries."+delivery.id+".";
        Inventory inv=Bukkit.createInventory(null,45,plugin.languages().text(player,"season-menu-title","%id%",delivery.id));
        toggle(inv,player,10,Material.NETHER_STAR,"season-enabled",plugin.getConfig().getBoolean(base+"season.enabled",false));
        ItemStack seasonItem=inv.getItem(10);if(seasonItem!=null){ItemMeta meta=seasonItem.getItemMeta();List<String> lore=new ArrayList<>(meta.getLore()==null?List.of():meta.getLore());lore.add(plugin.languages().text(player,"season-number","%number%",Long.toString(delivery.seasonNumber)));meta.setLore(lore);seasonItem.setItemMeta(meta);}
        toggle(inv,player,12,Material.REPEATER,"season-auto-renew",plugin.getConfig().getBoolean(base+"season.auto-renew",true));
        String period=plugin.getConfig().getString(base+"period","DAILY").toLowerCase(java.util.Locale.ROOT);
        inv.setItem(14,item(Material.CLOCK,plugin.languages().text(player,"season-period"),List.of(plugin.languages().text(player,"season-period-value","%period%",plugin.languages().text(player,"period-"+period)))));
        inv.setItem(22,item(Material.REDSTONE_TORCH,plugin.languages().text(player,"season-end-now"),List.of(plugin.languages().text(player,"season-end-now-lore"))));
        inv.setItem(40,item(Material.ARROW,plugin.languages().text(player,"editor-back"),List.of()));GuiStyle.decorate(inv,"season",player);player.openInventory(inv);
    }
    private void toggle(Inventory inv,Player player,int slot,Material material,String key,boolean enabled){ItemStack item=item(enabled?material:Material.GRAY_DYE,plugin.languages().text(player,key),List.of(plugin.languages().text(player,"season-toggle-state","%status%",plugin.languages().text(player,enabled?"feature-enabled":"feature-disabled")),plugin.languages().text(player,"season-toggle-help")));if(enabled)GuiStyle.glow(item);inv.setItem(slot,item);}
    private ItemStack item(Material material,String name,List<String> lore){ItemStack item=new ItemStack(material);ItemMeta meta=item.getItemMeta();meta.setDisplayName(name);meta.setLore(lore);item.setItemMeta(meta);return item;}
    @EventHandler public void click(InventoryClickEvent event){if(!(event.getWhoClicked() instanceof Player player))return;String id=editing.get(player.getUniqueId());if(id==null||!event.getView().getTitle().equals(plugin.languages().text(player,"season-menu-title","%id%",id)))return;event.setCancelled(true);Delivery delivery=plugin.deliveries().find(id);if(delivery==null)return;String base="deliveries."+id+".";if(event.getRawSlot()==40){plugin.editorMenu().open(player,delivery);return;}if(event.getRawSlot()==10){toggle(base+"season.enabled",false);open(player,delivery);return;}if(event.getRawSlot()==12){toggle(base+"season.auto-renew",true);open(player,delivery);return;}if(event.getRawSlot()==14){plugin.periodPresetMenu().openFromSeason(player,delivery);return;}if(event.getRawSlot()==22){if(plugin.deliveries().endSeason(delivery))plugin.languages().send(player,"season-ended");else plugin.languages().send(player,"season-not-active");open(player,delivery);}}
    private void toggle(String path,boolean defaultValue){plugin.getConfig().set(path,!plugin.getConfig().getBoolean(path,defaultValue));plugin.saveConfig();}
}
