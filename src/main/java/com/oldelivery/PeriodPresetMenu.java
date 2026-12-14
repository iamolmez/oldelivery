package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public final class PeriodPresetMenu implements Listener {
    private final OlDeliveryPlugin plugin; private final Map<UUID,String> editing=new HashMap<>();private final Set<UUID> returnSeason=new HashSet<>();private final Map<UUID,String> customInputs=new HashMap<>();
    public PeriodPresetMenu(OlDeliveryPlugin plugin){this.plugin=plugin;}
    public void open(Player p,Delivery d){open(p,d,false);}public void openFromSeason(Player p,Delivery d){open(p,d,true);}
    private void open(Player p,Delivery d,boolean season){editing.put(p.getUniqueId(),d.id);if(season)returnSeason.add(p.getUniqueId());else returnSeason.remove(p.getUniqueId());Inventory inv=Bukkit.createInventory(null,45,plugin.languages().text(p,"period-preset-title"));String selected=plugin.getConfig().getString("deliveries."+d.id+".period","DAILY");add(inv,p,10,"DAILY",Material.SUNFLOWER,1440,selected);add(inv,p,12,"WEEKLY",Material.CLOCK,10080,selected);add(inv,p,14,"MONTHLY",Material.WRITABLE_BOOK,43200,selected);add(inv,p,16,"CUSTOM",Material.COMPARATOR,plugin.getConfig().getLong("deliveries."+d.id+".duration-minutes",60),selected);add(inv,p,22,"UNLIMITED",Material.BEACON,0,selected);inv.setItem(40,item(Material.ARROW,plugin.languages().text(p,"editor-back"),List.of()));GuiStyle.decorate(inv,"period-presets",p);p.openInventory(inv);}
    private void add(Inventory inv,Player p,int slot,String key,Material material,long minutes,String selected){String duration=key.equals("UNLIMITED")?plugin.languages().text(p,"duration-unlimited"):DurationText.format(minutes,plugin.languages().language(p));ItemStack item=item(material,"§6"+plugin.languages().text(p,"period-"+key.toLowerCase(Locale.ROOT)),List.of(plugin.languages().text(p,"period-preset-duration","%minutes%",duration),plugin.languages().text(p,"period-preset-select")));if(key.equals(selected))GuiStyle.glow(item);inv.setItem(slot,item);}
    private ItemStack item(Material m,String n,List<String> l){ItemStack i=new ItemStack(m);ItemMeta meta=i.getItemMeta();meta.setDisplayName(n);meta.setLore(l);i.setItemMeta(meta);return i;}
    @EventHandler public void click(InventoryClickEvent e){if(!(e.getWhoClicked() instanceof Player p))return;String id=editing.get(p.getUniqueId());if(id==null||!e.getView().getTitle().equals(plugin.languages().text(p,"period-preset-title")))return;e.setCancelled(true);Delivery d=plugin.deliveries().find(id);if(d==null)return;if(e.getRawSlot()==40){back(p,d);return;}String period=switch(e.getRawSlot()){case 10->"DAILY";case 12->"WEEKLY";case 14->"MONTHLY";case 16->"CUSTOM";case 22->"UNLIMITED";default->null;};if(period==null)return;if(period.equals("CUSTOM")){customInputs.put(p.getUniqueId(),id);p.closeInventory();plugin.languages().send(p,"input-season-duration");return;}plugin.getConfig().set("deliveries."+id+".period",period);if(!period.equals("UNLIMITED"))plugin.getConfig().set("deliveries."+id+".duration-minutes",period.equals("DAILY")?1440:period.equals("WEEKLY")?10080:43200);plugin.saveConfig();plugin.languages().send(p,"period-preset-saved");open(p,d,returnSeason.contains(p.getUniqueId()));}
    private void back(Player p,Delivery d){if(returnSeason.remove(p.getUniqueId()))plugin.seasonMenu().open(p,d);else plugin.editorMenu().open(p,d);}
    @SuppressWarnings("deprecation") @EventHandler public void chat(AsyncPlayerChatEvent e){String id=customInputs.remove(e.getPlayer().getUniqueId());if(id==null)return;e.setCancelled(true);Bukkit.getScheduler().runTask(plugin,()->{Player p=e.getPlayer();Delivery d=plugin.deliveries().find(id);if(d==null)return;String value=e.getMessage().trim();if(value.equalsIgnoreCase("iptal")||value.equalsIgnoreCase("cancel")){open(p,d,returnSeason.contains(p.getUniqueId()));return;}try{long minutes=Math.max(1,DurationText.parseMinutes(value));plugin.getConfig().set("deliveries."+id+".period","CUSTOM");plugin.getConfig().set("deliveries."+id+".duration-minutes",minutes);plugin.saveConfig();plugin.languages().send(p,"period-preset-saved");}catch(Exception ignored){plugin.languages().send(p,"input-invalid");}open(p,d,returnSeason.contains(p.getUniqueId()));});}
}
