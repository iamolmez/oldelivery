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

public final class TownSettingsMenu implements Listener {
    private enum Input { BANK, LEVEL_XP, XP_LEVEL, COMPETITION }
    private final OlDeliveryPlugin plugin; private final Map<UUID, Input> inputs = new HashMap<>();
    public TownSettingsMenu(OlDeliveryPlugin plugin) { this.plugin = plugin; }
    public void open(Player player) {
        Inventory inv = Bukkit.createInventory(null, plugin.gui().size("town-settings",27), plugin.gui().title("town-settings",player,plugin.languages().text(player, "town-settings-title")));
        inv.setItem(10, item(Material.GOLD_INGOT, plugin.languages().text(player, "town-bank-reward"), plugin.getConfig().getDouble("towny.bank-reward")));
        inv.setItem(11, item(Material.EXPERIENCE_BOTTLE, plugin.languages().text(player, "town-level-xp"), plugin.getConfig().getInt("towny.level-xp-per-completion")));
        inv.setItem(12, item(Material.ENCHANTING_TABLE, plugin.languages().text(player, "town-xp-per-level"), plugin.getConfig().getInt("towny.xp-per-level")));
        inv.setItem(13, item(Material.DIAMOND, plugin.languages().text(player, "town-competition-bonus"), plugin.getConfig().getDouble("towny.competition-bonus")));
        boolean mayor = plugin.getConfig().getBoolean("towny.mayor-only-contracts", true);
        inv.setItem(15, item(mayor ? Material.LIME_DYE : Material.GRAY_DYE, plugin.languages().text(player, "town-mayor-only"), mayor ? plugin.languages().text(player, "yes") : plugin.languages().text(player, "no")));
        inv.setItem(22, item(Material.ARROW, plugin.languages().text(player, "editor-back"), ""));
        GuiStyle.decorate(inv,"town-settings",player);
        player.openInventory(inv);
    }
    private ItemStack item(Material material, String name, Object value) { ItemStack i = new ItemStack(material); ItemMeta m=i.getItemMeta();m.setDisplayName(name);m.setLore(List.of("§f"+value));i.setItemMeta(m);return i; }
    @EventHandler public void click(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p) || !e.getView().getTitle().equals(plugin.gui().title("town-settings",p,plugin.languages().text(p,"town-settings-title")))) return; e.setCancelled(true);
        Input input = switch(e.getRawSlot()){case 10->Input.BANK;case 11->Input.LEVEL_XP;case 12->Input.XP_LEVEL;case 13->Input.COMPETITION;default->null;};
        if(e.getRawSlot()==15){plugin.getConfig().set("towny.mayor-only-contracts",!plugin.getConfig().getBoolean("towny.mayor-only-contracts",true));plugin.saveConfig();open(p);return;}
        if(e.getRawSlot()==22){plugin.featureMenu().open(p);return;}
        if(input!=null){inputs.put(p.getUniqueId(),input);p.closeInventory();plugin.languages().send(p,"input-number");}
    }
    @SuppressWarnings("deprecation") @EventHandler public void chat(AsyncPlayerChatEvent e){Input input=inputs.remove(e.getPlayer().getUniqueId());if(input==null)return;e.setCancelled(true);Bukkit.getScheduler().runTask(plugin,()->apply(e.getPlayer(),input,e.getMessage()));}
    private void apply(Player p,Input input,String raw){try{if(raw.equalsIgnoreCase("iptal")||raw.equalsIgnoreCase("cancel")){open(p);return;}double value=Math.max(0,Double.parseDouble(raw.replace(',','.')));String path=switch(input){case BANK->"towny.bank-reward";case LEVEL_XP->"towny.level-xp-per-completion";case XP_LEVEL->"towny.xp-per-level";case COMPETITION->"towny.competition-bonus";};plugin.getConfig().set(path,value);plugin.saveConfig();plugin.languages().send(p,"input-saved");}catch(Exception ignored){plugin.languages().send(p,"input-invalid");}open(p);}
}
