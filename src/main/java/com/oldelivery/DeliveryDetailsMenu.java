package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class DeliveryDetailsMenu implements Listener {
    private static final class Holder implements InventoryHolder{
        private final String deliveryId;private final boolean town;private final int page;private Inventory inventory;
        private Holder(String deliveryId,boolean town,int page){this.deliveryId=deliveryId;this.town=town;this.page=page;}
        @Override public @NotNull Inventory getInventory(){return inventory;}
    }
    private final OlDeliveryPlugin plugin;private final NamespacedKey materialKey;
    public DeliveryDetailsMenu(OlDeliveryPlugin plugin){this.plugin=plugin;materialKey=new NamespacedKey(plugin,"delivery_detail_material");}

    public void open(Player player,Delivery delivery,boolean town,int requestedPage){
        if(delivery==null||!delivery.active){back(player,town);return;}
        plugin.deliveries().synchronizeRequirements(delivery);
        int size=plugin.gui().size("delivery-details",54);int content=Math.max(1,size-9);
        List<Material> materials=new ArrayList<>(delivery.requirements.keySet());int maxPage=Math.max(0,(materials.size()-1)/content);int page=Math.max(0,Math.min(requestedPage,maxPage));
        Holder holder=new Holder(delivery.id,town,page);String fallback=plugin.languages().text(player,"delivery-details-title","%name%",plugin.deliveries().displayName(delivery,player));
        Inventory inventory=Bukkit.createInventory(holder,size,plugin.gui().title("delivery-details",player,fallback).replace("%name%",plugin.deliveries().displayName(delivery,player)));holder.inventory=inventory;
        int slot=0;for(Material material:materials.stream().skip((long)page*content).limit(content).toList())inventory.setItem(slot++,requirement(player,delivery,material));
        if(materials.isEmpty())inventory.setItem(Math.min(22,size-1),item(Material.BARRIER,plugin.languages().text(player,"delivery-no-requirements"),List.of()));
        inventory.setItem(plugin.gui().slot("menus.delivery-details.slots.previous",45,size),item(Material.ARROW,plugin.languages().text(player,"previous-page"),List.of()));
        inventory.setItem(plugin.gui().slot("menus.delivery-details.slots.back",49,size),item(Material.OAK_DOOR,plugin.languages().text(player,"delivery-detail-back"),List.of()));
        inventory.setItem(plugin.gui().slot("menus.delivery-details.slots.next",53,size),item(Material.SPECTRAL_ARROW,plugin.languages().text(player,"next-page"),List.of()));
        GuiStyle.decorate(inventory,"delivery-details",player);player.openInventory(inventory);
    }

    private ItemStack requirement(Player player,Delivery delivery,Material material){
        int current=plugin.deliveries().progress(delivery,player).getOrDefault(material,0);int target=plugin.deliveries().target(delivery,player,material);
        List<String> lore=new ArrayList<>();
        if(plugin.deliveries().competition(delivery))lore.add(plugin.languages().text(player,"competition-progress","%amount%",Integer.toString(current)));
        else lore.add(plugin.languages().text(player,"remaining","%remaining%",Integer.toString(Math.max(0,target-current)),"%total%",Integer.toString(target)));
        lore.add(plugin.languages().text(player,"click-deliver"));
        ItemStack template=delivery.requirementItems.get(material);ItemStack icon=template==null?new ItemStack(material):template.clone();icon.setAmount(1);
        ItemMeta meta=icon.getItemMeta();meta.setDisplayName("§6"+GuiStyle.pretty(material));meta.setLore(lore);meta.getPersistentDataContainer().set(materialKey,PersistentDataType.STRING,material.name());icon.setItemMeta(meta);
        return plugin.gui().styleTemplate("delivery-details","requirement",icon,player);
    }

    @EventHandler public void click(InventoryClickEvent event){
        if(!(event.getWhoClicked() instanceof Player player)||!(event.getInventory().getHolder() instanceof Holder holder))return;event.setCancelled(true);
        Delivery delivery=plugin.deliveries().find(holder.deliveryId);if(delivery==null){back(player,holder.town);return;}int size=event.getInventory().getSize();
        if(event.getRawSlot()==plugin.gui().slot("menus.delivery-details.slots.previous",45,size)){open(player,delivery,holder.town,holder.page-1);return;}
        if(event.getRawSlot()==plugin.gui().slot("menus.delivery-details.slots.next",53,size)){open(player,delivery,holder.town,holder.page+1);return;}
        if(event.getRawSlot()==plugin.gui().slot("menus.delivery-details.slots.back",49,size)){back(player,holder.town);return;}
        ItemStack clicked=event.getCurrentItem();if(clicked==null||!clicked.hasItemMeta())return;String raw=clicked.getItemMeta().getPersistentDataContainer().get(materialKey,PersistentDataType.STRING);Material material=raw==null?null:Material.matchMaterial(raw);if(material==null)return;
        int amount=plugin.deliveries().deliver(player,delivery,material);
        if(amount>0)plugin.languages().send(player,"delivered","%amount%",Integer.toString(amount),"%material%",GuiStyle.pretty(material));else plugin.languages().send(player,"nothing-to-deliver");
        if(delivery.active&&plugin.deliveries().active(player).contains(delivery))open(player,delivery,holder.town,holder.page);else back(player,holder.town);
    }

    private void back(Player player,boolean town){if(town)plugin.menu().openTown(player);else plugin.menu().open(player);}
    private ItemStack item(Material material,String name,List<String> lore){ItemStack item=new ItemStack(material);ItemMeta meta=item.getItemMeta();meta.setDisplayName(name);meta.setLore(lore);item.setItemMeta(meta);return item;}
}
