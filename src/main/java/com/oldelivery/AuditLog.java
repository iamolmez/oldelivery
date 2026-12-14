package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class AuditLog implements Listener {
    private final OlDeliveryPlugin plugin; private final File file; private final YamlConfiguration data;
    public AuditLog(OlDeliveryPlugin plugin) {
        this.plugin = plugin;
        File folder = new File(plugin.getDataFolder(), "logs"); if (!folder.exists()) folder.mkdirs();
        file = new File(folder, "audit.yml"); File legacy = new File(plugin.getDataFolder(), "audit.yml");
        if (!file.exists() && legacy.exists()) try { java.nio.file.Files.move(legacy.toPath(), file.toPath()); }
        catch (IOException exception) { plugin.getLogger().warning("Eski audit dosyasi tasinamadi: " + exception.getMessage()); }
        data = YamlConfiguration.loadConfiguration(file);
    }

    public synchronized void log(Player player, String action) {
        List<String> entries = new ArrayList<>(data.getStringList("entries"));
        entries.add(0, Instant.now() + "|" + player.getName() + "|" + action);
        if (entries.size() > 500) entries = new ArrayList<>(entries.subList(0, 500));
        data.set("entries", entries); try { data.save(file); } catch (IOException exception) { plugin.getLogger().warning(exception.getMessage()); }
    }

    public void open(Player player) {
        Inventory inventory = Bukkit.createInventory(null, plugin.gui().size("audit",54), plugin.gui().title("audit",player,plugin.languages().text(player, "audit-title"))); int slot = 0;
        for (String raw : data.getStringList("entries")) {
            if (slot >= 45) break; String[] parts = raw.split("\\|", 3); if (parts.length != 3) continue;
            String date; try { date = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss").withZone(ZoneId.of(plugin.getConfig().getString("timezone", "Europe/Istanbul"))).format(Instant.parse(parts[0])); }
            catch (Exception ignored) { date = parts[0]; }
            ItemStack item = new ItemStack(Material.WRITABLE_BOOK); ItemMeta meta = item.getItemMeta(); meta.setDisplayName("§6" + parts[1]); meta.setLore(List.of("§f" + parts[2], "§7" + date)); item.setItemMeta(meta); inventory.setItem(slot++, item);
        }
        ItemStack back=new ItemStack(Material.ARROW);ItemMeta backMeta=back.getItemMeta();backMeta.setDisplayName(plugin.languages().text(player,"dashboard-back"));back.setItemMeta(backMeta);inventory.setItem(49,back);
        GuiStyle.decorate(inventory,"audit",player);
        player.openInventory(inventory);
    }

    @EventHandler public void onClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player && event.getView().getTitle().equals(plugin.gui().title("audit",player,plugin.languages().text(player, "audit-title")))) { event.setCancelled(true); if(event.getRawSlot()==49)plugin.dashboard().open(player); }
    }
}
