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

import java.time.YearMonth;
import java.util.List;

public final class AdminDashboard implements Listener {
    private final OlDeliveryPlugin plugin;public AdminDashboard(OlDeliveryPlugin plugin){this.plugin=plugin;}
    public void open(Player player){int size=plugin.gui().size("admin-dashboard",36);String title=plugin.gui().title("admin-dashboard",player,plugin.languages().text(player,"admin-dashboard-title"));Inventory inv=Bukkit.createInventory(null,size,title);button(inv,"create",10,size,Material.WRITABLE_BOOK,player,"dashboard-create");button(inv,"manage",12,size,Material.CHEST,player,"dashboard-manage");button(inv,"settings",14,size,Material.COMPARATOR,player,"dashboard-settings");button(inv,"npc",16,size,Material.VILLAGER_SPAWN_EGG,player,"dashboard-npc");button(inv,"categories",19,size,Material.BOOKSHELF,player,"dashboard-categories");button(inv,"calendar",21,size,Material.CLOCK,player,"dashboard-monthly-calendar");button(inv,"templates",23,size,Material.KNOWLEDGE_BOOK,player,"dashboard-templates");button(inv,"audit",25,size,Material.LECTERN,player,"dashboard-audit");GuiStyle.decorate(inv,"admin-dashboard",player);player.openInventory(inv);}
    private void button(Inventory inv,String key,int fallback,int size,Material fallbackMaterial,Player player,String message){int slot=plugin.gui().slot("menus.admin-dashboard.slots."+key,fallback,size);Material material=plugin.gui().material("menus.admin-dashboard.icons."+key,fallbackMaterial);inv.setItem(slot,item(player,material,plugin.languages().text(player,message)));}
    private ItemStack item(Player player,Material material,String name){ItemStack item=new ItemStack(material);ItemMeta meta=item.getItemMeta();meta.setDisplayName(name);meta.setLore(List.of(plugin.languages().text(player,"dashboard-click")));item.setItemMeta(meta);return item;}
    @EventHandler public void click(InventoryClickEvent event){if(!(event.getWhoClicked() instanceof Player player)||!event.getView().getTitle().equals(plugin.gui().title("admin-dashboard",player,plugin.languages().text(player,"admin-dashboard-title"))))return;event.setCancelled(true);int size=event.getInventory().getSize();int slot=event.getRawSlot();if(slot==s("create",10,size))plugin.creationWizard().open(player);else if(slot==s("manage",12,size))plugin.adminMenu().open(player);else if(slot==s("settings",14,size))plugin.settingsMenu().open(player);else if(slot==s("npc",16,size))plugin.npcMenu().open(player);else if(slot==s("categories",19,size))plugin.categoryMenu().open(player);else if(slot==s("calendar",21,size))plugin.monthlyCalendarMenu().open(player,YearMonth.now());else if(slot==s("templates",23,size))plugin.templateMenu().open(player);else if(slot==s("audit",25,size))plugin.audit().open(player);}
    private int s(String key,int fallback,int size){return plugin.gui().slot("menus.admin-dashboard.slots."+key,fallback,size);}
}
