package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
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
import java.util.Map;
import java.util.UUID;

public final class MenuListener implements Listener {
    private static final class Holder implements InventoryHolder{
        private final boolean town;private Inventory inventory;
        private Holder(boolean town){this.town=town;}
        @Override public @NotNull Inventory getInventory(){return inventory;}
    }
    private final OlDeliveryPlugin plugin;
    private final NamespacedKey deliveryKey;
    private final NamespacedKey contractKey;
    private final Map<UUID,Integer> pages=new java.util.HashMap<>();
    private record ViewEntry(Delivery delivery,boolean contract){}

    public MenuListener(OlDeliveryPlugin plugin){
        this.plugin=plugin;
        deliveryKey=new NamespacedKey(plugin,"menu_delivery");
        contractKey=new NamespacedKey(plugin,"town_contract");
    }

    public void open(Player player){open(player,false);}
    public void openTown(Player player){open(player,true);}

    private void open(Player player,boolean townOnly){
        String menuId=townOnly?"town-delivery-list":"delivery-list";
        String title=plugin.gui().title(menuId,player,plugin.languages().text(player,townOnly?"town-menu-title":"menu-title"));
        Holder holder=new Holder(townOnly);Inventory inventory=Bukkit.createInventory(holder,plugin.gui().size(menuId,54),title);holder.inventory=inventory;
        List<ViewEntry> entries=new ArrayList<>();
        for(Delivery delivery:plugin.deliveries().active(player).stream().filter(value->townOnly==(value.type==Delivery.Type.TOWN)).toList()){
            UUID townKey=plugin.deliveries().progressKey(player,delivery);
            boolean contract=townOnly&&plugin.getConfig().getBoolean("deliveries."+delivery.id+".contracts-enabled",true)
                    &&townKey!=null&&!delivery.acceptedGroups.contains(townKey);
            entries.add(new ViewEntry(delivery,contract));
        }
        int maxPage=Math.max(0,(entries.size()-1)/45);
        int page=Math.max(0,Math.min(pages.getOrDefault(player.getUniqueId(),0),maxPage));pages.put(player.getUniqueId(),page);
        if(entries.isEmpty())inventory.setItem(22,item(Material.BARRIER,plugin.languages().text(player,"no-active"),List.of()));
        else{
            int slot=0;
            for(ViewEntry view:entries.stream().skip(page*45L).limit(45).toList()){
                Delivery delivery=view.delivery();
                if(view.contract()){inventory.setItem(slot++,contract(player,delivery));continue;}
                inventory.setItem(slot++,deliveryIcon(player,delivery,menuId));
            }
        }
        inventory.setItem(45,item(Material.ARROW,plugin.languages().text(player,"previous-page"),List.of()));
        inventory.setItem(53,item(Material.SPECTRAL_ARROW,plugin.languages().text(player,"next-page"),List.of()));
        if(plugin.feature("leaderboards"))inventory.setItem(48,item(Material.GOLDEN_HELMET,plugin.languages().text(player,"leaderboard-open"),List.of()));
        if(plugin.feature("history")&&(plugin.feature("player-history")||player.hasPermission("oldelivery.admin")))inventory.setItem(50,item(Material.BOOK,plugin.languages().text(player,"history-open"),List.of()));
        if(plugin.towny().available())inventory.setItem(49,item(Material.BELL,plugin.languages().text(player,"town-leaderboard-open"),List.of()));
        if(plugin.towny().available())inventory.setItem(51,item(Material.OAK_DOOR,plugin.languages().text(player,townOnly?"delivery-menu-back":"town-menu-open"),List.of()));
        GuiStyle.decorate(inventory,menuId,player);player.openInventory(inventory);
    }

    private ItemStack contract(Player player,Delivery delivery){
        List<String> lore=new ArrayList<>();
        delivery.requirements.forEach((material,amount)->lore.add("§7• §f"+amount+"x §e"+GuiStyle.pretty(material)));
        lore.add("");lore.add(plugin.languages().text(player,plugin.towny().isMayor(player)?"town-contract-click":"town-contract-mayor-only"));
        ItemStack item=item(Material.WRITABLE_BOOK,plugin.languages().text(player,"town-contract-item","%name%",plugin.deliveries().displayName(delivery,player)),lore);
        ItemMeta meta=item.getItemMeta();tag(meta,delivery.id);meta.getPersistentDataContainer().set(contractKey,PersistentDataType.BYTE,(byte)1);item.setItemMeta(meta);return item;
    }

    private ItemStack deliveryIcon(Player player,Delivery delivery,String menuId){
        Map<Material,Integer> progress=plugin.deliveries().progress(delivery,player);
        int current=0,total=0;
        for(Material material:delivery.requirements.keySet()){
            int value=progress.getOrDefault(material,0);current=safeAdd(current,value);
            if(!plugin.deliveries().competition(delivery))total=safeAdd(total,plugin.deliveries().target(delivery,player,material));
        }
        List<String> lore=new ArrayList<>();
        lore.add(plugin.languages().text(player,"delivery-requirements-count","%amount%",Integer.toString(delivery.requirements.size())));
        if(plugin.deliveries().competition(delivery))lore.add(plugin.languages().text(player,"competition-progress","%amount%",Integer.toString(current)));
        else lore.add(plugin.languages().text(player,"delivery-overall-progress","%current%",Integer.toString(current),"%total%",Integer.toString(total)));
        String typeKey=delivery.type==Delivery.Type.SHARED?"type-shared":delivery.type==Delivery.Type.PERSONAL?"type-personal":"type-town";
        lore.add(plugin.languages().text(player,"delivery-type","%type%",plugin.languages().text(player,typeKey)));
        if(plugin.deliveries().seasonEnabled(delivery))lore.add(plugin.languages().text(player,"season-number","%number%",Long.toString(delivery.seasonNumber)));
        lore.add(plugin.languages().text(player,"your-contribution","%amount%",Integer.toString(delivery.contributions.getOrDefault(player.getUniqueId(),0))));
        lore.add(plugin.languages().text(player,"ends-in","%minutes%",plugin.deliveries().durationText(delivery,player)));
        String description=plugin.deliveries().description(delivery,player);if(!description.isBlank())lore.add("§7"+description);
        lore.add(ChatColor.GRAY+"ID: "+delivery.id);appendRewards(player,delivery,lore);lore.add("");lore.add(plugin.languages().text(player,"click-view-requirements"));
        if(plugin.deliveries().competition(delivery))lore.add(plugin.languages().text(player,"competition-leaderboard-click"));
        ItemStack configured=plugin.getConfig().getItemStack("deliveries."+delivery.id+".icon");
        Material fallback=plugin.gui().material("menus."+menuId+".icons.delivery",Material.CHEST);
        ItemStack icon=configured==null||configured.getType().isAir()?new ItemStack(fallback):configured.clone();icon.setAmount(1);
        ItemMeta meta=icon.getItemMeta();meta.setDisplayName("§6"+plugin.deliveries().displayName(delivery,player));meta.setLore(lore);tag(meta,delivery.id);icon.setItemMeta(meta);
        return plugin.gui().styleTemplate(menuId,"delivery",icon,player);
    }

    private int safeAdd(int left,int right){return left>Integer.MAX_VALUE-Math.max(0,right)?Integer.MAX_VALUE:left+Math.max(0,right);}
    private void tag(ItemMeta meta,String delivery){meta.getPersistentDataContainer().set(deliveryKey,PersistentDataType.STRING,delivery);}

    private void appendRewards(Player player,Delivery delivery,List<String> lore){
        String base="deliveries."+delivery.id+".rewards.";int xp=plugin.getConfig().getInt(base+"experience",0);
        int items=plugin.getConfig().getList(base+"items",List.of()).size();int commands=plugin.getConfig().getStringList(base+"commands").size();double money=plugin.getConfig().getDouble(base+"money",0);
        if(xp<=0&&items==0&&commands==0&&money<=0)return;lore.add("");lore.add(plugin.languages().text(player,"reward-preview"));
        if(xp>0)lore.add(plugin.languages().text(player,"reward-xp-preview","%amount%",Integer.toString(xp)));
        if(items>0)lore.add(plugin.languages().text(player,"reward-items-preview","%amount%",Integer.toString(items)));
        if(commands>0)lore.add(plugin.languages().text(player,"reward-commands-preview","%amount%",Integer.toString(commands)));
        if(money>0&&plugin.feature("vault-economy"))lore.add(plugin.languages().text(player,"reward-money-preview","%amount%",String.format(java.util.Locale.US,"%.2f",money)));
    }

    private ItemStack item(Material material,String name,List<String> lore){ItemStack item=new ItemStack(material);ItemMeta meta=item.getItemMeta();meta.setDisplayName(name);meta.setLore(new ArrayList<>(lore));item.setItemMeta(meta);return item;}

    @EventHandler public void onClick(InventoryClickEvent event){
        if(!(event.getWhoClicked() instanceof Player player)||!(event.getInventory().getHolder() instanceof Holder holder))return;
        boolean town=holder.town;
        event.setCancelled(true);ItemStack clicked=event.getCurrentItem();if(clicked==null)return;
        if(event.getRawSlot()==45){pages.compute(player.getUniqueId(),(id,value)->Math.max(0,(value==null?0:value)-1));open(player,town);return;}
        if(event.getRawSlot()==53){pages.merge(player.getUniqueId(),1,Integer::sum);open(player,town);return;}
        if(event.getRawSlot()==48&&clicked.getType()==Material.GOLDEN_HELMET&&plugin.feature("leaderboards")){plugin.statsMenu().openLeaderboard(player);return;}
        if(event.getRawSlot()==50&&clicked.getType()==Material.BOOK&&plugin.feature("history")&&(plugin.feature("player-history")||player.hasPermission("oldelivery.admin"))){plugin.statsMenu().openHistory(player);return;}
        if(event.getRawSlot()==49&&clicked.getType()==Material.BELL&&plugin.towny().available()){plugin.statsMenu().openTownLeaderboard(player);return;}
        if(event.getRawSlot()==51&&clicked.getType()==Material.OAK_DOOR){if(town)open(player);else openTown(player);return;}
        ItemMeta meta=clicked.getItemMeta();String id=meta.getPersistentDataContainer().get(deliveryKey,PersistentDataType.STRING);if(id==null)return;
        Delivery delivery=plugin.deliveries().find(id);if(delivery==null)return;
        if(meta.getPersistentDataContainer().has(contractKey,PersistentDataType.BYTE)){plugin.deliveries().acceptTownContract(player,delivery);openTown(player);return;}
        if(event.isShiftClick()&&plugin.deliveries().competition(delivery)){plugin.statsMenu().openDeliveryLeaderboard(player,delivery);return;}
        plugin.deliveryDetails().open(player,delivery,town,0);
    }
}
