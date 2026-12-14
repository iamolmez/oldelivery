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

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public final class CalendarAssignmentMenu implements Listener {
    private record Choice(String type,String id,String name) { }
    private static final class Holder implements InventoryHolder {
        private final LocalDate date; private final int page; private Inventory inventory;
        private Holder(LocalDate date,int page){this.date=date;this.page=page;}
        @Override public @NotNull Inventory getInventory(){return inventory;}
    }
    private final OlDeliveryPlugin plugin;
    private final NamespacedKey typeKey,idKey;

    public CalendarAssignmentMenu(OlDeliveryPlugin plugin) {
        this.plugin=plugin; typeKey=new NamespacedKey(plugin,"calendar_type"); idKey=new NamespacedKey(plugin,"calendar_id");
    }

    public void open(Player player,LocalDate date){open(player,date,0);}
    private void open(Player player,LocalDate date,int requested) {
        int size=plugin.gui().size("calendar-picker",54), content=Math.max(1,size-9);
        List<Choice> choices=new ArrayList<>();
        for(String id:plugin.categories().ids())choices.add(new Choice("CATEGORY",id,id));
        for(Delivery delivery:plugin.deliveries().all())choices.add(new Choice("DELIVERY",delivery.id,plugin.deliveries().displayName(delivery,player)));
        int max=Math.max(0,(choices.size()-1)/content), page=Math.max(0,Math.min(requested,max));
        Holder holder=new Holder(date,page);
        String fallback=plugin.languages().text(player,"calendar-picker-title","%date%",date.toString());
        String title=plugin.gui().title("calendar-picker",player,fallback).replace("%date%",date.toString());
        Inventory inv=Bukkit.createInventory(holder,size,title);holder.inventory=inv;
        int slot=0;
        for(Choice choice:choices.stream().skip((long)page*content).limit(content).toList()){
            boolean category=choice.type.equals("CATEGORY");
            Material material=plugin.gui().material("menus.calendar-picker.icons."+(category?"category":"delivery"),category?Material.BOOKSHELF:Material.CHEST);
            List<String> lore=category?List.of(plugin.languages().text(player,"calendar-type-category")):List.of("§7ID: "+choice.id,plugin.languages().text(player,"calendar-type-delivery"));
            inv.setItem(slot++,tag(item(material,(category?"§b":"§6")+choice.name,lore),choice.type,choice.id));
        }
        inv.setItem(s("previous",45,size),item(plugin.gui().material("menus.calendar-picker.icons.previous",Material.ARROW),plugin.languages().text(player,"previous-page"),List.of()));
        inv.setItem(s("back",49,size),item(plugin.gui().material("menus.calendar-picker.icons.back",Material.OAK_DOOR),plugin.languages().text(player,"editor-back"),List.of()));
        inv.setItem(s("next",53,size),item(plugin.gui().material("menus.calendar-picker.icons.next",Material.SPECTRAL_ARROW),plugin.languages().text(player,"next-page"),List.of()));
        GuiStyle.decorate(inv,"calendar-picker",player);player.openInventory(inv);
    }

    private int s(String key,int fallback,int size){return plugin.gui().slot("menus.calendar-picker.slots."+key,fallback,size);}
    private ItemStack tag(ItemStack item,String type,String id){ItemMeta meta=item.getItemMeta();meta.getPersistentDataContainer().set(typeKey,PersistentDataType.STRING,type);meta.getPersistentDataContainer().set(idKey,PersistentDataType.STRING,id);item.setItemMeta(meta);return item;}
    private ItemStack item(Material material,String name,List<String> lore){ItemStack item=new ItemStack(material);ItemMeta meta=item.getItemMeta();meta.setDisplayName(name);meta.setLore(new ArrayList<>(lore));item.setItemMeta(meta);return item;}

    @EventHandler public void click(InventoryClickEvent event){
        if(!(event.getWhoClicked() instanceof Player player)||!(event.getInventory().getHolder() instanceof Holder holder))return;
        event.setCancelled(true);int size=event.getInventory().getSize();
        if(event.getRawSlot()==s("previous",45,size)){open(player,holder.date,holder.page-1);return;}
        if(event.getRawSlot()==s("next",53,size)){open(player,holder.date,holder.page+1);return;}
        if(event.getRawSlot()==s("back",49,size)){plugin.monthlyCalendarMenu().open(player,YearMonth.from(holder.date));return;}
        ItemStack clicked=event.getCurrentItem();if(clicked==null||!clicked.hasItemMeta())return;
        String type=clicked.getItemMeta().getPersistentDataContainer().get(typeKey,PersistentDataType.STRING);
        String id=clicked.getItemMeta().getPersistentDataContainer().get(idKey,PersistentDataType.STRING);
        if(type==null||id==null)return;
        if(plugin.monthlyCalendar().assign(holder.date,type,id))plugin.languages().send(player,"calendar-assigned","%date%",holder.date.toString(),"%id%",id);
        else plugin.languages().send(player,"calendar-assignment-limit");
        plugin.monthlyCalendarMenu().open(player,YearMonth.from(holder.date));
    }
}
