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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CompetitionMenu implements Listener {
    private record RankInput(String deliveryId,int rank){}
    private final OlDeliveryPlugin plugin;private final Map<UUID,String> editing=new HashMap<>();private final Map<UUID,RankInput> inputs=new HashMap<>();
    public CompetitionMenu(OlDeliveryPlugin plugin){this.plugin=plugin;}
    public void open(Player player,Delivery delivery){editing.put(player.getUniqueId(),delivery.id);String base="deliveries."+delivery.id+".";Inventory inv=Bukkit.createInventory(null,45,plugin.languages().text(player,"competition-menu-title","%id%",delivery.id));toggle(inv,player,10,plugin.getConfig().getBoolean(base+"competition.enabled",false));inv.setItem(12,item(Material.GOLDEN_HELMET,plugin.languages().text(player,"delivery-leaderboard-open"),List.of(plugin.languages().text(player,"season-leaderboard-lore"))));rank(inv,player,20,delivery,1,Material.GOLD_INGOT);rank(inv,player,22,delivery,2,Material.IRON_INGOT);rank(inv,player,24,delivery,3,Material.COPPER_INGOT);inv.setItem(40,item(Material.ARROW,plugin.languages().text(player,"editor-back"),List.of()));GuiStyle.decorate(inv,"competition",player);player.openInventory(inv);}
    private void toggle(Inventory inv,Player player,int slot,boolean enabled){ItemStack item=item(enabled?Material.DIAMOND:Material.GRAY_DYE,plugin.languages().text(player,"competition-enabled"),List.of(plugin.languages().text(player,"season-toggle-state","%status%",plugin.languages().text(player,enabled?"feature-enabled":"feature-disabled")),plugin.languages().text(player,"season-toggle-help")));if(enabled)GuiStyle.glow(item);inv.setItem(slot,item);}
    private void rank(Inventory inv,Player player,int slot,Delivery delivery,int rank,Material material){String path="deliveries."+delivery.id+".competition.rank-rewards."+rank+".commands";List<String> commands=plugin.getConfig().getStringList(path);String command=commands.stream().findFirst().orElse(plugin.languages().text(player,"none"));inv.setItem(slot,item(material,plugin.languages().text(player,"competition-rank-title","%rank%",Integer.toString(rank)),List.of(plugin.languages().text(player,"competition-rank-command","%command%",command,"%amount%",Integer.toString(commands.size())),plugin.languages().text(player,"competition-rank-help"))));}
    private ItemStack item(Material material,String name,List<String> lore){ItemStack item=new ItemStack(material);ItemMeta meta=item.getItemMeta();meta.setDisplayName(name);meta.setLore(lore);item.setItemMeta(meta);return item;}
    @EventHandler public void click(InventoryClickEvent event){if(!(event.getWhoClicked() instanceof Player player))return;String id=editing.get(player.getUniqueId());if(id==null||!event.getView().getTitle().equals(plugin.languages().text(player,"competition-menu-title","%id%",id)))return;event.setCancelled(true);Delivery delivery=plugin.deliveries().find(id);if(delivery==null)return;String base="deliveries."+id+".";if(event.getRawSlot()==40){plugin.editorMenu().open(player,delivery);return;}if(event.getRawSlot()==10){plugin.getConfig().set(base+"competition.enabled",!plugin.getConfig().getBoolean(base+"competition.enabled",false));plugin.saveConfig();open(player,delivery);return;}if(event.getRawSlot()==12){plugin.statsMenu().openDeliveryLeaderboard(player,delivery,true);return;}int rank=event.getRawSlot()==20?1:event.getRawSlot()==22?2:event.getRawSlot()==24?3:0;if(rank==0)return;String path=base+"competition.rank-rewards."+rank+".commands";if(event.isRightClick()){plugin.getConfig().set(path,List.of());plugin.saveConfig();plugin.languages().send(player,"competition-rank-cleared");open(player,delivery);return;}inputs.put(player.getUniqueId(),new RankInput(id,rank));player.closeInventory();plugin.languages().send(player,"input-competition-rank-command","%rank%",Integer.toString(rank));}
    @SuppressWarnings("deprecation") @EventHandler public void chat(AsyncPlayerChatEvent event){RankInput input=inputs.remove(event.getPlayer().getUniqueId());if(input==null)return;event.setCancelled(true);Bukkit.getScheduler().runTask(plugin,()->apply(event.getPlayer(),input,event.getMessage().trim()));}
    private void apply(Player player,RankInput input,String value){Delivery delivery=plugin.deliveries().find(input.deliveryId());if(delivery==null)return;if(value.equalsIgnoreCase("iptal")||value.equalsIgnoreCase("cancel")){open(player,delivery);return;}String command=value.startsWith("/")?value.substring(1):value;String path="deliveries."+delivery.id+".competition.rank-rewards."+input.rank()+".commands";List<String> commands=new ArrayList<>(plugin.getConfig().getStringList(path));commands.add(command);plugin.getConfig().set(path,commands);plugin.saveConfig();plugin.languages().send(player,"input-saved");open(player,delivery);}
}
