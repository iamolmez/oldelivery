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

public final class ContributionPeriodMenu implements Listener {
    private record Input(String period, boolean command) {}
    private final OlDeliveryPlugin plugin; private final Map<UUID, Input> inputs=new HashMap<>();
    public ContributionPeriodMenu(OlDeliveryPlugin plugin){this.plugin=plugin;}
    public void open(Player player){Inventory inv=Bukkit.createInventory(null,45,plugin.languages().text(player,"period-rewards-title"));add(inv,player,11,"daily",Material.SUNFLOWER);add(inv,player,13,"weekly",Material.CLOCK);add(inv,player,15,"monthly",Material.WRITABLE_BOOK);inv.setItem(40,item(Material.ARROW,plugin.languages().text(player,"editor-back"),List.of()));GuiStyle.decorate(inv,"contribution-rewards",player);player.openInventory(inv);}
    private void add(Inventory inv,Player p,int slot,String period,Material material){String path="contribution-period-rewards."+period+".";String command=plugin.getConfig().getStringList(path+"commands").stream().findFirst().orElse("-");boolean enabled=plugin.getConfig().getBoolean(path+"enabled",true);ItemStack display=item(material,"§6"+plugin.languages().text(p,"period-"+period),List.of(plugin.languages().text(p,"period-reward-status","%status%",plugin.languages().text(p,enabled?"feature-enabled":"feature-disabled")),plugin.languages().text(p,"period-reward-lore","%threshold%",Integer.toString(plugin.getConfig().getInt(path+"threshold",0)),"%command%",command),plugin.languages().text(p,"period-reward-help")));if(enabled)GuiStyle.glow(display);inv.setItem(slot,display);}
    private ItemStack item(Material m,String name,List<String> lore){ItemStack i=new ItemStack(m);ItemMeta meta=i.getItemMeta();meta.setDisplayName(name);meta.setLore(lore);i.setItemMeta(meta);return i;}
    @EventHandler public void click(InventoryClickEvent e){if(!(e.getWhoClicked() instanceof Player p)||!e.getView().getTitle().equals(plugin.languages().text(p,"period-rewards-title")))return;e.setCancelled(true);if(e.getRawSlot()==40){plugin.settingsMenu().open(p);return;}String period=e.getRawSlot()==11?"daily":e.getRawSlot()==13?"weekly":e.getRawSlot()==15?"monthly":null;if(period==null)return;String path="contribution-period-rewards."+period+".";if(e.isShiftClick()){plugin.getConfig().set(path+"enabled",!plugin.getConfig().getBoolean(path+"enabled",true));plugin.saveConfig();plugin.languages().send(p,"period-reward-toggled","%period%",plugin.languages().text(p,"period-"+period),"%status%",plugin.languages().text(p,plugin.getConfig().getBoolean(path+"enabled",true)?"feature-enabled":"feature-disabled"));open(p);return;}inputs.put(p.getUniqueId(),new Input(period,e.isRightClick()));p.closeInventory();plugin.languages().send(p,e.isRightClick()?"input-period-command":"input-period-threshold");}
    @SuppressWarnings("deprecation") @EventHandler public void chat(AsyncPlayerChatEvent e){Input input=inputs.remove(e.getPlayer().getUniqueId());if(input==null)return;e.setCancelled(true);Bukkit.getScheduler().runTask(plugin,()->apply(e.getPlayer(),input,e.getMessage().trim()));}
    private void apply(Player p,Input input,String value){if(value.equalsIgnoreCase("cancel")||value.equalsIgnoreCase("iptal")){plugin.languages().send(p,"input-cancelled");open(p);return;}try{String path="contribution-period-rewards."+input.period()+".";if(input.command()){plugin.getConfig().set(path+"commands",value.equalsIgnoreCase("clear")||value.equalsIgnoreCase("temizle")?List.of():List.of(value));}else plugin.getConfig().set(path+"threshold",Math.max(0,Integer.parseInt(value)));plugin.saveConfig();plugin.languages().send(p,"input-saved");}catch(Exception ignored){plugin.languages().send(p,"input-invalid");}open(p);}
}
