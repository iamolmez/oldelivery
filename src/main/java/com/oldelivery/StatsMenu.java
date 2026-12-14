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

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class StatsMenu implements Listener {
    private final OlDeliveryPlugin plugin;
    private final Map<UUID,String> deliveryBoards=new java.util.HashMap<>();
    private final java.util.Set<UUID> adminDeliveryBoards=new java.util.HashSet<>();
    public StatsMenu(OlDeliveryPlugin plugin) { this.plugin = plugin; }

    public void openLeaderboard(Player player) {
        Inventory inventory = Bukkit.createInventory(null, plugin.gui().size("leaderboard",54), plugin.gui().title("leaderboard",player,plugin.languages().text(player, "leaderboard-title")));
        int slot = 0;
        for (var entry : plugin.dataStore().leaderboard().entrySet()) {
            if(slot>=45)break;
            inventory.setItem(slot++, item(Material.PLAYER_HEAD, "§6#" + slot + " §f" + entry.getKey(),
                    List.of(plugin.languages().text(player, "contribution-total", "%amount%", Long.toString(entry.getValue())))));
        }
        inventory.setItem(49, back(player));
        GuiStyle.decorate(inventory,"leaderboard",player);
        player.openInventory(inventory);
    }

    public void openHistory(Player player) {
        if(!plugin.feature("history")||!plugin.feature("player-history")&&!player.hasPermission("oldelivery.admin")){plugin.languages().send(player,"history-hidden");plugin.menu().open(player);return;}
        Inventory inventory = Bukkit.createInventory(null, plugin.gui().size("history",54), plugin.gui().title("history",player,plugin.languages().text(player, "history-title")));
        int slot = 0;
        for (String raw : plugin.dataStore().history()) {
            if (slot >= 45) break;
            String[] values = raw.split("\\|", 3);
            if (values.length != 3) continue;
            String date;
            try { date = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.of(plugin.getConfig().getString("timezone", "Europe/Istanbul"))).format(Instant.parse(values[0])); }
            catch (Exception ignored) { date = values[0]; }
            boolean success = Boolean.parseBoolean(values[2]);
            inventory.setItem(slot++, item(success ? Material.LIME_DYE : Material.RED_DYE, "§6" + values[1], List.of(plugin.languages().text(player, success ? "history-success" : "history-failed"), "§7" + date)));
        }
        inventory.setItem(49, back(player));
        GuiStyle.decorate(inventory,"history",player);
        player.openInventory(inventory);
    }

    public void openTownLeaderboard(Player player) {
        Inventory inventory = Bukkit.createInventory(null, plugin.gui().size("town-leaderboard",54), plugin.gui().title("town-leaderboard",player,plugin.languages().text(player, "town-leaderboard-title"))); int slot = 0;
        for (var entry : plugin.dataStore().townLeaderboard().entrySet()) { if(slot>=45)break; inventory.setItem(slot++, item(Material.BELL, "§6#" + slot + " §f" + entry.getKey(), List.of(plugin.languages().text(player, "contribution-total", "%amount%", Long.toString(entry.getValue()))))); }
        inventory.setItem(49, back(player));
        GuiStyle.decorate(inventory,"town-leaderboard",player);
        player.openInventory(inventory);
    }

    public void openDeliveryLeaderboard(Player player,Delivery delivery){openDeliveryLeaderboard(player,delivery,false);}
    public void openDeliveryLeaderboard(Player player,Delivery delivery,boolean adminReturn){
        deliveryBoards.put(player.getUniqueId(),delivery.id);
        if(adminReturn)adminDeliveryBoards.add(player.getUniqueId());else adminDeliveryBoards.remove(player.getUniqueId());
        Inventory inventory=Bukkit.createInventory(null,plugin.gui().size("delivery-leaderboard",54),plugin.gui().title("delivery-leaderboard",player,plugin.languages().text(player,"delivery-leaderboard-title","%name%",plugin.deliveries().displayName(delivery,player))).replace("%name%",plugin.deliveries().displayName(delivery,player)));
        int slot=0;
        for(var entry:delivery.contributions.entrySet().stream().sorted(Map.Entry.<UUID,Integer>comparingByValue().reversed()).limit(45).toList()){
            String name=plugin.dataStore().playerName(entry.getKey());
            inventory.setItem(slot++,item(Material.PLAYER_HEAD,"§6#"+slot+" §f"+name,List.of(plugin.languages().text(player,"contribution-total","%amount%",Integer.toString(entry.getValue())))));
        }
        inventory.setItem(49,back(player));GuiStyle.decorate(inventory,"delivery-leaderboard",player);player.openInventory(inventory);
    }

    private ItemStack item(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material); ItemMeta meta = item.getItemMeta(); meta.setDisplayName(name); meta.setLore(lore); item.setItemMeta(meta); return item;
    }
    private ItemStack back(Player player){return item(Material.ARROW,plugin.languages().text(player,"editor-back"),List.of());}

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();
        String boardId=deliveryBoards.get(player.getUniqueId());Delivery board=boardId==null?null:plugin.deliveries().find(boardId);
        String boardTitle=board==null?"":plugin.gui().title("delivery-leaderboard",player,plugin.languages().text(player,"delivery-leaderboard-title","%name%",plugin.deliveries().displayName(board,player))).replace("%name%",board==null?"":plugin.deliveries().displayName(board,player));
        if(board!=null&&title.equals(boardTitle)){event.setCancelled(true);if(event.getRawSlot()==49){if(adminDeliveryBoards.remove(player.getUniqueId()))plugin.competitionMenu().open(player,board);else if(board.type==Delivery.Type.TOWN)plugin.menu().openTown(player);else plugin.menu().open(player);}return;}
        String leaderboardTitle=plugin.gui().title("leaderboard",player,plugin.languages().text(player,"leaderboard-title"));String historyTitle=plugin.gui().title("history",player,plugin.languages().text(player,"history-title"));String townTitle=plugin.gui().title("town-leaderboard",player,plugin.languages().text(player,"town-leaderboard-title"));
        if (title.equals(leaderboardTitle) || title.equals(historyTitle) || title.equals(townTitle)) {
            event.setCancelled(true);
            if(event.getRawSlot()==49){if(title.equals(townTitle))plugin.menu().openTown(player);else plugin.menu().open(player);}
        }
    }
}
