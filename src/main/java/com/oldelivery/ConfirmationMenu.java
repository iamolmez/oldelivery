package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public final class ConfirmationMenu implements Listener {
    public enum Action { DELETE, CLEAR_REQUIREMENTS, CLEAR_ITEMS, CLEAR_RANDOM, CLEAR_TIMES, CLEAR_COMMANDS, SET_NPC, REMOVE_NPC }
    private record Pending(Action action, String deliveryId, Location location) { }
    private final OlDeliveryPlugin plugin; private final Map<UUID, Pending> pending = new HashMap<>();
    public ConfirmationMenu(OlDeliveryPlugin plugin) { this.plugin = plugin; }
    public void open(Player player, Action action, Delivery delivery) { open(player, new Pending(action, delivery == null ? null : delivery.id, null)); }
    public void npc(Player player) { open(player, new Pending(Action.SET_NPC, null, player.getLocation().clone())); }
    public void removeNpc(Player player) { open(player, new Pending(Action.REMOVE_NPC, null, null)); }
    private void open(Player player, Pending value) {
        pending.put(player.getUniqueId(), value); Inventory inventory = Bukkit.createInventory(null, plugin.gui().size("confirmation",27), plugin.gui().title("confirmation",player,plugin.languages().text(player, "confirm-title")));
        inventory.setItem(11, item(Material.LIME_CONCRETE, plugin.languages().text(player, "confirm-yes")));
        inventory.setItem(15, item(Material.RED_CONCRETE, plugin.languages().text(player, "confirm-no"))); GuiStyle.decorate(inventory,"confirmation",player); player.openInventory(inventory);
    }
    private ItemStack item(Material material,String name){ItemStack i=new ItemStack(material);ItemMeta m=i.getItemMeta();m.setDisplayName(name);i.setItemMeta(m);return i;}
    @EventHandler public void click(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || !event.getView().getTitle().equals(plugin.gui().title("confirmation",player,plugin.languages().text(player,"confirm-title")))) return;
        event.setCancelled(true); Pending value = pending.remove(player.getUniqueId()); if(value==null)return;
        if(event.getRawSlot()==15){if(value.deliveryId()==null)plugin.dashboard().open(player);else {Delivery back=plugin.deliveries().find(value.deliveryId());if(back!=null)plugin.editorMenu().open(player,back);else plugin.adminMenu().open(player);}return;} if(event.getRawSlot()!=11)return;
        Delivery delivery=value.deliveryId()==null?null:plugin.deliveries().find(value.deliveryId());
        switch(value.action()){
            case DELETE->{if(delivery!=null)plugin.deliveries().delete(delivery);}
            case CLEAR_REQUIREMENTS->{if(delivery!=null){plugin.getConfig().set("deliveries."+delivery.id+".requirements",new LinkedHashMap<>());plugin.getConfig().set("deliveries."+delivery.id+".requirement-items",new LinkedHashMap<>());delivery.requirements.clear();delivery.requirementItems.clear();if(plugin.deliveries().stopIfInvalid(delivery))plugin.languages().send(player,"delivery-stopped-no-requirements");}}
            case CLEAR_ITEMS->clear(delivery,"rewards.items");case CLEAR_RANDOM->clear(delivery,"rewards.random-items");case CLEAR_TIMES->clear(delivery,"times");case CLEAR_COMMANDS->clear(delivery,"rewards.commands");
            case SET_NPC->{if(value.location()!=null)plugin.setNpcLocation(value.location());}
            case REMOVE_NPC->plugin.npcService().removeConfigured();
        }
        plugin.saveConfig();plugin.audit().log(player,"confirmed "+value.action()+" "+value.deliveryId());
        if(value.action()==Action.REMOVE_NPC)plugin.languages().send(player,"npc-removed");else plugin.languages().send(player,"input-saved");
        if(value.action()==Action.SET_NPC||value.action()==Action.REMOVE_NPC)plugin.dashboard().open(player);else if(value.action()==Action.DELETE)plugin.adminMenu().open(player);else if(delivery!=null)plugin.editorMenu().open(player,delivery);else plugin.dashboard().open(player);
    }
    private void clear(Delivery delivery,String child){if(delivery!=null)plugin.getConfig().set("deliveries."+delivery.id+"."+child,new ArrayList<>());}
}
