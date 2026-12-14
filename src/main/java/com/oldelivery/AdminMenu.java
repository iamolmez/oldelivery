package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public final class AdminMenu implements Listener {
    private final OlDeliveryPlugin plugin;
    private final java.util.Map<java.util.UUID, Integer> pages = new java.util.HashMap<>();
    private final java.util.Map<java.util.UUID, Filter> filters = new java.util.HashMap<>();
    private final java.util.Map<java.util.UUID, String> searches = new java.util.HashMap<>();
    private final java.util.Set<java.util.UUID> awaitingSearch = new java.util.HashSet<>();
    private enum Filter { ALL, ACTIVE, TOWN }
    public AdminMenu(OlDeliveryPlugin plugin) { this.plugin = plugin; }

    public void open(Player player) {
        Inventory inventory = Bukkit.createInventory(null, plugin.gui().size("admin-deliveries",54), plugin.gui().title("admin-deliveries",player,plugin.languages().text(player, "admin-title")));
        int page = pages.getOrDefault(player.getUniqueId(), 0); Filter filter = filters.getOrDefault(player.getUniqueId(), Filter.ALL);
        String search = searches.getOrDefault(player.getUniqueId(), "").toLowerCase(java.util.Locale.ROOT);
        java.util.List<Delivery> deliveries = plugin.deliveries().all().stream().filter(delivery -> filter == Filter.ALL || filter == Filter.ACTIVE && delivery.active || filter == Filter.TOWN && delivery.type == Delivery.Type.TOWN)
                .filter(delivery -> search.isBlank() || delivery.id.toLowerCase(java.util.Locale.ROOT).contains(search) || plugin.deliveries().displayName(delivery, player).toLowerCase(java.util.Locale.ROOT).contains(search)).toList();
        int maxPage = Math.max(0, (deliveries.size() - 1) / 45); page = Math.min(page, maxPage); pages.put(player.getUniqueId(), page);
        int slot = 0;
        for (Delivery delivery : deliveries.stream().skip(page * 45L).limit(45).toList()) {
            ItemStack configuredIcon = plugin.getConfig().getItemStack("deliveries." + delivery.id + ".icon");
            ItemStack icon = configuredIcon == null ? new ItemStack(delivery.active ? Material.LIME_DYE : Material.GRAY_DYE) : configuredIcon.clone();
            ItemMeta meta = icon.getItemMeta();
            meta.setDisplayName(ChatColor.GOLD + plugin.deliveries().displayName(delivery, player));
            String type = plugin.languages().text(player, delivery.type == Delivery.Type.SHARED ? "type-shared" : delivery.type == Delivery.Type.PERSONAL ? "type-personal" : "type-town");
            meta.setLore(List.of(
                    ChatColor.DARK_GRAY + "ID: " + delivery.id,
                    delivery.active ? plugin.languages().text(player, "status-active") : plugin.languages().text(player, "status-inactive"),
                    plugin.languages().text(player, "admin-type", "%type%", type),
                    plugin.languages().text(player, "admin-left-start"),
                    plugin.languages().text(player, "admin-right-type"),
                    plugin.languages().text(player, "admin-shift-edit")
            ));
            icon.setItemMeta(meta);
            inventory.setItem(slot++, icon);
        }
        inventory.setItem(49, nav(Material.OAK_DOOR, plugin.languages().text(player, "dashboard-back")));
        inventory.setItem(45, nav(Material.ARROW, plugin.languages().text(player, "previous-page")));
        String filterName = plugin.languages().text(player, filter == Filter.ALL ? "filter-all" : filter == Filter.ACTIVE ? "filter-active" : "filter-town");
        ItemStack filterItem = nav(Material.HOPPER, plugin.languages().text(player, "filter-label", "%filter%", filterName)); ItemMeta filterMeta=filterItem.getItemMeta();filterMeta.setLore(List.of(plugin.languages().text(player,"search-lore")));filterItem.setItemMeta(filterMeta);inventory.setItem(46, filterItem);
        inventory.setItem(53, nav(Material.SPECTRAL_ARROW, plugin.languages().text(player, "next-page")));
        GuiStyle.decorate(inventory,"admin-deliveries",player);
        player.openInventory(inventory);
    }

    private ItemStack nav(Material material, String name) { ItemStack item = new ItemStack(material); ItemMeta meta=item.getItemMeta();meta.setDisplayName(name);item.setItemMeta(meta);return item; }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!event.getView().getTitle().equals(plugin.gui().title("admin-deliveries",player,plugin.languages().text(player, "admin-title")))) return;
        event.setCancelled(true);
        if (!player.hasPermission("oldelivery.admin") || event.getCurrentItem() == null) return;
        if (event.getRawSlot() == 49 && event.getCurrentItem().getType() == Material.OAK_DOOR) { plugin.dashboard().open(player); return; }
        if (event.getRawSlot() == 45) { pages.compute(player.getUniqueId(), (id,page)->Math.max(0,(page==null?0:page)-1)); open(player); return; }
        if (event.getRawSlot() == 53) { pages.merge(player.getUniqueId(),1,Integer::sum); open(player); return; }
        if (event.getRawSlot() == 46 && event.isRightClick()) { awaitingSearch.add(player.getUniqueId());player.closeInventory();plugin.languages().send(player,"input-search");return; }
        if (event.getRawSlot() == 46) { Filter current=filters.getOrDefault(player.getUniqueId(),Filter.ALL);filters.put(player.getUniqueId(),current==Filter.ALL?Filter.ACTIVE:current==Filter.ACTIVE?Filter.TOWN:Filter.ALL);pages.put(player.getUniqueId(),0);open(player);return; }
        if (event.getRawSlot() == 52 && event.getCurrentItem().getType() == Material.LECTERN) { plugin.audit().open(player); return; }
        if (event.getRawSlot() == 47 && event.getCurrentItem().getType() == Material.KNOWLEDGE_BOOK) { plugin.templateMenu().open(player); return; }
        if (event.getRawSlot() == 50 && event.getCurrentItem().getType() == Material.COMPARATOR) {
            plugin.settingsMenu().open(player);
            return;
        }
        if (event.getRawSlot() == 48 && event.getCurrentItem().getType() == Material.WRITABLE_BOOK) {
            ItemStack held = player.getInventory().getItemInMainHand();
            if (held.getType().isAir()) { plugin.languages().send(player, "editor-held-needed"); return; }
            Delivery created = plugin.deliveries().create(held.getType(), held.getAmount());
            plugin.audit().log(player, "create " + created.id);
            plugin.languages().send(player, "admin-created", "%id%", created.id);
            plugin.editorMenu().open(player, created);
            return;
        }
        if (event.getRawSlot() == 49 && event.getCurrentItem().getType() == Material.VILLAGER_SPAWN_EGG) {
            plugin.confirmations().npc(player);
            return;
        }
        String id = event.getCurrentItem().getItemMeta().getLore() == null ? "" : event.getCurrentItem().getItemMeta().getLore().stream().filter(line -> ChatColor.stripColor(line).startsWith("ID: ")).map(line -> ChatColor.stripColor(line).substring(4)).findFirst().orElse("");
        plugin.deliveries().all().stream().filter(d -> d.id.equals(id)).findFirst().ifPresent(delivery -> {
            if (event.getClick() == ClickType.SHIFT_LEFT) {
                plugin.editorMenu().open(player, delivery);
                return;
            }
            if (event.getClick() == ClickType.RIGHT || event.getClick() == ClickType.SHIFT_RIGHT) plugin.deliveries().toggleType(delivery);
            else if (!plugin.deliveries().start(delivery)) plugin.languages().send(player, plugin.deliveries().startProblemMessage(delivery),"%id%",delivery.id);
            plugin.audit().log(player, "delivery-action " + delivery.id + " " + event.getClick());
        });
        if (event.getClick() != ClickType.SHIFT_LEFT) open(player);
    }

    @SuppressWarnings("deprecation") @EventHandler public void search(AsyncPlayerChatEvent event) {
        if(!awaitingSearch.remove(event.getPlayer().getUniqueId()))return;event.setCancelled(true);String value=event.getMessage().trim();
        Bukkit.getScheduler().runTask(plugin,()->{if(value.equalsIgnoreCase("temizle")||value.equalsIgnoreCase("clear"))searches.remove(event.getPlayer().getUniqueId());else searches.put(event.getPlayer().getUniqueId(),value);pages.put(event.getPlayer().getUniqueId(),0);open(event.getPlayer());});
    }
}
