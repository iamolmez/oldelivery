package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class MonthlyCalendarMenu implements Listener {
    private static final class Holder implements InventoryHolder{private final YearMonth month;private Inventory inventory;private Holder(YearMonth month){this.month=month;}@Override public @NotNull Inventory getInventory(){return inventory;}}
    private final OlDeliveryPlugin plugin;private final Map<UUID,LocalDate> timeInputs=new HashMap<>();
    public MonthlyCalendarMenu(OlDeliveryPlugin plugin){this.plugin=plugin;}
    public void open(Player player,YearMonth month){int size=plugin.gui().size("monthly-calendar",54);Holder holder=new Holder(month);Locale locale=plugin.languages().language(player).equals("tr")?Locale.forLanguageTag("tr-TR"):Locale.ENGLISH;String monthName=month.format(DateTimeFormatter.ofPattern("MMMM yyyy",locale));String title=plugin.gui().title("monthly-calendar",plugin.languages().text(player,"monthly-calendar-title","%month%",monthName)).replace("%month%",monthName);Inventory inv=Bukkit.createInventory(holder,size,title);holder.inventory=inv;int start=plugin.gui().slot("menus.monthly-calendar.day-start-slot",9,size);int maxContent=Math.max(0,size-9);for(int day=1;day<=month.lengthOfMonth()&&start+day-1<maxContent;day++){LocalDate date=month.atDay(day);MonthlyCalendarManager.Assignment assignment=plugin.monthlyCalendar().assignment(date);Material material=assignment==null?plugin.gui().material("menus.monthly-calendar.icons.empty-day",Material.PAPER):assignment.category()?plugin.gui().material("menus.monthly-calendar.icons.category-day",Material.BOOKSHELF):plugin.gui().material("menus.monthly-calendar.icons.delivery-day",Material.CHEST);List<String> lore=new ArrayList<>();if(assignment==null)lore.add(plugin.languages().text(player,"calendar-unassigned"));else{lore.add(plugin.languages().text(player,"calendar-assignment","%type%",plugin.languages().text(player,assignment.category()?"calendar-type-category":"calendar-type-delivery"),"%id%",assignment.id()));lore.add(plugin.languages().text(player,"calendar-assignment-time","%time%",assignment.time()));MonthlyCalendarManager.Conflict conflict=plugin.monthlyCalendar().conflict(date);if(conflict!=MonthlyCalendarManager.Conflict.NONE)lore.add(plugin.languages().text(player,conflict==MonthlyCalendarManager.Conflict.MISSING_TARGET?"calendar-warning-missing":"calendar-warning-duplicate"));}lore.add(plugin.languages().text(player,"calendar-day-controls"));inv.setItem(start+day-1,item(material,"§6"+day+" §7- §f"+date.getDayOfWeek().getDisplayName(java.time.format.TextStyle.SHORT,locale),lore));}
        set(inv,slot("previous",45,size),item(plugin.gui().material("menus.monthly-calendar.icons.previous",Material.ARROW),plugin.languages().text(player,"previous-month"),List.of()));set(inv,slot("today",47,size),item(plugin.gui().material("menus.monthly-calendar.icons.today",Material.CLOCK),plugin.languages().text(player,"current-month"),List.of()));set(inv,slot("back",49,size),item(Material.OAK_DOOR,plugin.languages().text(player,"editor-back"),List.of()));set(inv,slot("copy",51,size),item(plugin.gui().material("menus.monthly-calendar.icons.copy",Material.MAP),plugin.languages().text(player,"calendar-copy-next"),List.of(plugin.languages().text(player,"calendar-copy-next-lore"))));set(inv,slot("next",53,size),item(plugin.gui().material("menus.monthly-calendar.icons.next",Material.SPECTRAL_ARROW),plugin.languages().text(player,"next-month"),List.of()));GuiStyle.decorate(inv,"monthly-calendar",player);player.openInventory(inv);}
    private int slot(String key,int fallback,int size){return plugin.gui().slot("menus.monthly-calendar.slots."+key,fallback,size);}private void set(Inventory inv,int slot,ItemStack item){inv.setItem(slot,item);}private ItemStack item(Material material,String name,List<String> lore){ItemStack item=new ItemStack(material);ItemMeta meta=item.getItemMeta();meta.setDisplayName(name);meta.setLore(lore);item.setItemMeta(meta);return item;}
    @EventHandler public void click(InventoryClickEvent event){if(!(event.getWhoClicked() instanceof Player player)||!(event.getInventory().getHolder() instanceof Holder holder))return;event.setCancelled(true);int size=event.getInventory().getSize();if(event.getRawSlot()==slot("previous",45,size)){open(player,holder.month.minusMonths(1));return;}if(event.getRawSlot()==slot("next",53,size)){open(player,holder.month.plusMonths(1));return;}if(event.getRawSlot()==slot("today",47,size)){open(player,YearMonth.now());return;}if(event.getRawSlot()==slot("back",49,size)){plugin.categoryMenu().open(player);return;}if(event.getRawSlot()==slot("copy",51,size)){MonthlyCalendarManager.CopyResult result=plugin.monthlyCalendar().copyMonth(holder.month,holder.month.plusMonths(1));plugin.languages().send(player,"calendar-copy-result","%copied%",Integer.toString(result.copied()),"%conflicts%",Integer.toString(result.conflicts()),"%invalid%",Integer.toString(result.invalid()));open(player,holder.month.plusMonths(1));return;}int start=plugin.gui().slot("menus.monthly-calendar.day-start-slot",9,size);int day=event.getRawSlot()-start+1;if(day<1||day>holder.month.lengthOfMonth())return;LocalDate date=holder.month.atDay(day);if(event.getClick()==ClickType.DROP||event.getClick()==ClickType.CONTROL_DROP){plugin.monthlyCalendar().clear(date);plugin.languages().send(player,"calendar-cleared");open(player,holder.month);return;}if(event.isRightClick()){if(plugin.monthlyCalendar().assignment(date)==null){plugin.languages().send(player,"calendar-select-first");return;}timeInputs.put(player.getUniqueId(),date);player.closeInventory();plugin.languages().send(player,"input-calendar-time","%date%",date.toString());return;}plugin.calendarAssignmentMenu().open(player,date);}
    @SuppressWarnings("deprecation") @EventHandler public void chat(AsyncPlayerChatEvent event){LocalDate date=timeInputs.remove(event.getPlayer().getUniqueId());if(date==null)return;event.setCancelled(true);Bukkit.getScheduler().runTask(plugin,()->{Player player=event.getPlayer();String value=event.getMessage().trim();if(value.equalsIgnoreCase("iptal")||value.equalsIgnoreCase("cancel")){open(player,YearMonth.from(date));return;}try{plugin.monthlyCalendar().setTime(date,value);plugin.languages().send(player,"input-saved");}catch(Exception ignored){plugin.languages().send(player,"input-invalid");}open(player,YearMonth.from(date));});}
}
