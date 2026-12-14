package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class EditorMenu implements Listener {
    private final OlDeliveryPlugin plugin;
    private final Map<UUID, String> editing = new HashMap<>();
    private final Map<UUID, Category> categories = new HashMap<>();
    private final Map<UUID, Map<Integer, Integer>> visibleActions = new HashMap<>();
    private final Map<UUID, InputMode> inputs = new HashMap<>();
    private final Map<UUID, Material> requirementMaterials = new HashMap<>();
    private final Map<UUID, ItemStack> requirementItemTemplates = new HashMap<>();
    private final Map<UUID, ItemStack> randomRewardItems = new HashMap<>();
    private enum InputMode { TIME, XP, COMMAND, DURATION, REQUIREMENT_AMOUNT, REQUIREMENT_POINTS, RANDOM_CHANCE, MONEY, DYNAMIC_FACTOR, NAME_TR, NAME_EN, DESC_TR, DESC_EN }
    private enum Category { GENERAL, SCHEDULE, REQUIREMENTS, REWARDS, TOWN, PRESENTATION }

    public EditorMenu(OlDeliveryPlugin plugin) { this.plugin = plugin; }

    public void open(Player player, Delivery delivery) {
        editing.put(player.getUniqueId(), delivery.id);
        String title = plugin.gui().title("delivery-editor",player,plugin.languages().text(player, "editor-title", "%id%", delivery.id)).replace("%id%",delivery.id);
        Inventory inventory = Bukkit.createInventory(null, plugin.gui().size("delivery-editor",54), title);
        addCategoryButtons(player, inventory);
        inventory.setItem(11, button(Material.CHEST, plugin.languages().text(player, "editor-requirement"), requirementLore(player,delivery)));
        inventory.setItem(15, button(Material.DIAMOND, plugin.languages().text(player, "editor-reward"), List.of()));
        inventory.setItem(14, button(Material.CHEST_MINECART, plugin.languages().text(player, "reward-manager"), List.of()));
        inventory.setItem(10, button(Material.BARRIER, plugin.languages().text(player, "editor-clear-requirements"), List.of()));
        inventory.setItem(16, button(Material.LAVA_BUCKET, plugin.languages().text(player, "editor-clear-items"), List.of()));
        inventory.setItem(17, button(Material.ENDER_CHEST, plugin.languages().text(player, "editor-random-reward"), List.of()));
        inventory.setItem(26, button(Material.CAULDRON, plugin.languages().text(player, "editor-clear-random"), List.of()));
        long duration = plugin.getConfig().getLong("deliveries." + delivery.id + ".duration-minutes", 60);
        List<String> durationLore = List.of(plugin.languages().text(player, "editor-duration", "%minutes%", DurationText.format(duration,plugin.languages().language(player))));
        inventory.setItem(20, button(Material.RED_DYE, plugin.languages().text(player, "editor-duration-down"), durationLore));
        inventory.setItem(24, button(Material.LIME_DYE, plugin.languages().text(player, "editor-duration-up"), durationLore));
        inventory.setItem(18, button(Material.PAPER, plugin.languages().text(player, "editor-duration-exact"), durationLore));
        inventory.setItem(31, button(Material.CLOCK, plugin.languages().text(player, "editor-add-time"), plugin.getConfig().getStringList("deliveries." + delivery.id + ".times")));
        inventory.setItem(29, button(Material.REPEATER, plugin.languages().text(player, "editor-exact-time"), List.of()));
        inventory.setItem(33, button(Material.EXPERIENCE_BOTTLE, plugin.languages().text(player, "editor-xp"), List.of()));
        inventory.setItem(38, button(Material.COMMAND_BLOCK, plugin.languages().text(player, "editor-command"), List.of()));
        inventory.setItem(37, button(Material.GOLD_INGOT, plugin.languages().text(player, "editor-money"), List.of()));
        inventory.setItem(27, button(Material.MILK_BUCKET, plugin.languages().text(player, "editor-clear-times"), List.of()));
        inventory.setItem(34, button(Material.STRUCTURE_VOID, plugin.languages().text(player, "editor-clear-commands"), List.of()));
        boolean enabled = plugin.getConfig().getBoolean("deliveries." + delivery.id + ".enabled", true);
        inventory.setItem(36, button(enabled ? Material.LIME_CONCRETE : Material.RED_CONCRETE,
                plugin.languages().text(player, "editor-enabled"), List.of(plugin.languages().text(player, "editor-enabled-state", "%state%", plugin.languages().text(player, enabled ? "yes" : "no")))));
        String typeKey = delivery.type == Delivery.Type.SHARED ? "type-shared" : delivery.type == Delivery.Type.PERSONAL ? "type-personal" : "type-town";
        Material typeIcon = delivery.type == Delivery.Type.SHARED ? Material.ENDER_CHEST : delivery.type == Delivery.Type.PERSONAL ? Material.PLAYER_HEAD : Material.BELL;
        inventory.setItem(35, button(typeIcon, plugin.languages().text(player, "editor-task-type"), List.of(
                plugin.languages().text(player, "editor-task-type-lore", "%type%", plugin.languages().text(player, typeKey)),
                plugin.languages().text(player, "editor-task-type-click"))));
        inventory.setItem(40, button(Material.EMERALD_BLOCK, plugin.languages().text(player, "editor-start"), List.of()));
        inventory.setItem(30, button(Material.CLOCK, plugin.languages().text(player, "calendar-open"), List.of()));
        String period=plugin.getConfig().getString("deliveries." + delivery.id + ".period","DAILY");
        inventory.setItem(32, button(Material.SUNFLOWER, plugin.languages().text(player,"editor-period"),List.of(plugin.languages().text(player,"editor-period-value","%period%",plugin.languages().text(player,"period-"+period.toLowerCase(Locale.ROOT))))));
        inventory.setItem(28,button(Material.NETHER_STAR,plugin.languages().text(player,"season-settings"),List.of(plugin.languages().text(player,"season-settings-lore"))));
        inventory.setItem(39,button(Material.DIAMOND,plugin.languages().text(player,"competition-settings"),List.of(plugin.languages().text(player,"competition-settings-lore"))));
        inventory.setItem(41, button(Material.YELLOW_CONCRETE, plugin.languages().text(player, "test-start"), List.of()));
        inventory.setItem(42, button(Material.MAP, plugin.languages().text(player, "clone-delivery"), List.of()));
        inventory.setItem(43, button(Material.KNOWLEDGE_BOOK, plugin.languages().text(player, "save-template"), List.of()));
        boolean contracts = plugin.getConfig().getBoolean("deliveries." + delivery.id + ".contracts-enabled", true);
        inventory.setItem(9, button(contracts ? Material.LIME_DYE : Material.GRAY_DYE, plugin.languages().text(player, "editor-contracts"), List.of()));
        boolean dynamic = plugin.getConfig().getBoolean("deliveries." + delivery.id + ".dynamic.enabled", false);
        inventory.setItem(12, button(dynamic ? Material.LIME_DYE : Material.GRAY_DYE, plugin.languages().text(player, "editor-dynamic"), List.of()));
        inventory.setItem(13, button(Material.SLIME_BALL, plugin.languages().text(player, "editor-dynamic-factor"), List.of()));
        inventory.setItem(19, button(Material.OAK_SIGN, plugin.languages().text(player, "editor-name-tr"), List.of()));
        inventory.setItem(21, button(Material.BIRCH_SIGN, plugin.languages().text(player, "editor-name-en"), List.of()));
        inventory.setItem(22, button(Material.WRITABLE_BOOK, plugin.languages().text(player, "editor-description-tr"), List.of()));
        inventory.setItem(23, button(Material.BOOK, plugin.languages().text(player, "editor-description-en"), List.of()));
        inventory.setItem(25, button(Material.ITEM_FRAME, plugin.languages().text(player, "editor-icon"), List.of()));
        inventory.setItem(49, button(Material.ARROW, plugin.languages().text(player, "editor-back"), List.of()));
        inventory.setItem(44, button(Material.TNT, plugin.languages().text(player, "editor-delete"), List.of(plugin.languages().text(player, "editor-delete-lore"))));
        filterCategory(player, inventory);
        GuiStyle.decorate(inventory,"delivery-editor",player);
        player.openInventory(inventory);
    }

    private void addCategoryButtons(Player player, Inventory inventory) {
        Category active = categories.getOrDefault(player.getUniqueId(), Category.GENERAL);
        inventory.setItem(0, categoryButton(Material.COMPASS, plugin.languages().text(player, "category-general"), active == Category.GENERAL));
        inventory.setItem(1, categoryButton(Material.CLOCK, plugin.languages().text(player, "category-schedule"), active == Category.SCHEDULE));
        inventory.setItem(2, categoryButton(Material.CHEST, plugin.languages().text(player, "category-requirements"), active == Category.REQUIREMENTS));
        inventory.setItem(3, categoryButton(Material.EMERALD, plugin.languages().text(player, "category-rewards"), active == Category.REWARDS));
        inventory.setItem(4, categoryButton(Material.BELL, plugin.languages().text(player, "category-town"), active == Category.TOWN));
        inventory.setItem(5, categoryButton(Material.NAME_TAG, plugin.languages().text(player, "category-presentation"), active == Category.PRESENTATION));
    }

    private ItemStack categoryButton(Material material, String name, boolean active) {
        ItemStack item = button(material, (active ? "§a» " : "§7") + name, List.of()); if (active) GuiStyle.glow(item); return item;
    }

    private void filterCategory(Player player, Inventory inventory) {
        Category category = categories.getOrDefault(player.getUniqueId(), Category.GENERAL);
        int[] actions = switch (category) {
            case GENERAL -> new int[]{35, 36, 18, 20, 24, 40, 41, 42, 43, 44};
            case SCHEDULE -> new int[]{32, 30, 29, 31, 27, 28, 39};
            case REQUIREMENTS -> new int[]{11, 10, 12, 13};
            case REWARDS -> new int[]{15, 14, 17, 33, 37, 38, 16, 26, 34};
            case TOWN -> new int[]{9, 12, 13};
            case PRESENTATION -> new int[]{19, 21, 22, 23, 25};
        };
        int[] positions = switch (actions.length) {
            case 3 -> new int[]{20, 22, 24};
            case 4 -> new int[]{19, 21, 23, 25};
            case 5 -> new int[]{19, 20, 22, 24, 25};
            case 9 -> new int[]{19, 20, 21, 22, 23, 24, 29, 31, 33};
            default -> new int[]{19, 20, 21, 22, 23, 24, 25, 29, 31, 33};
        };
        Map<Integer, ItemStack> items = new LinkedHashMap<>();
        for (int action : actions) if (inventory.getItem(action) != null) items.put(action, inventory.getItem(action).clone());
        for (int slot = 6; slot < 49; slot++) inventory.setItem(slot, null);
        Map<Integer, Integer> mapping = new HashMap<>(); int index = 0;
        for (var entry : items.entrySet()) { int position = positions[index++]; inventory.setItem(position, entry.getValue()); mapping.put(position, entry.getKey()); }
        visibleActions.put(player.getUniqueId(), mapping);
    }

    private ItemStack button(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(new ArrayList<>(lore));
        item.setItemMeta(meta);
        return item;
    }

    private List<String> requirementLore(Player player,Delivery delivery){List<String> lore=new ArrayList<>();delivery.requirements.forEach((material,amount)->lore.add("§f"+GuiStyle.pretty(material)+" §7x"+amount+" §6("+plugin.getConfig().getInt("deliveries."+delivery.id+".contribution-points."+material.name(),1)+" "+plugin.languages().text(player,"contribution-points-short")+")"));lore.add(plugin.languages().text(player,"editor-requirement-add-more"));return lore;}

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String id = editing.get(player.getUniqueId());
        if (id == null || !event.getView().getTitle().equals(plugin.gui().title("delivery-editor",player,plugin.languages().text(player, "editor-title", "%id%", id)).replace("%id%",id))) return;
        event.setCancelled(true);
        Delivery delivery = plugin.deliveries().all().stream().filter(value -> value.id.equals(id)).findFirst().orElse(null);
        if (delivery == null) return;
        if (event.getRawSlot() >= 0 && event.getRawSlot() <= 5) {
            categories.put(player.getUniqueId(), Category.values()[event.getRawSlot()]); open(player, delivery); return;
        }
        int actionSlot = visibleActions.getOrDefault(player.getUniqueId(), Map.of()).getOrDefault(event.getRawSlot(), event.getRawSlot());
        plugin.audit().log(player, "editor " + id + " slot=" + actionSlot);
        switch (actionSlot) {
            case 11 -> {plugin.requirementMenu().open(player,delivery);return;}
            case 15 -> saveReward(player, delivery);
            case 14 -> { plugin.rewardMenu().open(player, delivery); return; }
            case 10 -> { plugin.confirmations().open(player, ConfirmationMenu.Action.CLEAR_REQUIREMENTS, delivery); return; }
            case 16 -> { plugin.confirmations().open(player, ConfirmationMenu.Action.CLEAR_ITEMS, delivery); return; }
            case 17 -> saveRandomReward(player);
            case 26 -> { plugin.confirmations().open(player, ConfirmationMenu.Action.CLEAR_RANDOM, delivery); return; }
            case 20 -> changeDuration(delivery, -5);
            case 24 -> changeDuration(delivery, 5);
            case 18 -> { requestInput(player, InputMode.DURATION, "input-duration"); return; }
            case 31 -> addCurrentTime(player, delivery);
            case 29 -> { requestInput(player, InputMode.TIME, "input-time"); return; }
            case 33 -> { requestInput(player, InputMode.XP, "input-xp"); return; }
            case 38 -> { requestInput(player, InputMode.COMMAND, "input-command"); return; }
            case 37 -> { requestInput(player, InputMode.MONEY, "input-money"); return; }
            case 27 -> { plugin.confirmations().open(player, ConfirmationMenu.Action.CLEAR_TIMES, delivery); return; }
            case 34 -> { plugin.confirmations().open(player, ConfirmationMenu.Action.CLEAR_COMMANDS, delivery); return; }
            case 36 -> toggleEnabled(delivery);
            case 35 -> plugin.deliveries().toggleType(delivery);
            case 40 -> { if (!plugin.deliveries().start(delivery)) plugin.languages().send(player, plugin.deliveries().startProblemMessage(delivery),"%id%",delivery.id); }
            case 30 -> { plugin.calendarMenu().open(player, delivery); return; }
            case 32 -> {plugin.periodPresetMenu().open(player,delivery);return;}
            case 28 -> {plugin.seasonMenu().open(player,delivery);return;}
            case 39 -> {plugin.competitionMenu().open(player,delivery);return;}
            case 41 -> { if (plugin.deliveries().startTest(delivery)) plugin.languages().send(player, "test-started"); else plugin.languages().send(player, plugin.deliveries().startProblemMessage(delivery),"%id%",delivery.id); }
            case 42 -> {
                Delivery clone = plugin.deliveries().cloneDelivery(delivery);
                plugin.languages().send(player, "delivery-cloned", "%id%", clone.id);
                open(player, clone); return;
            }
            case 43 -> { plugin.templateMenu().save(delivery); plugin.languages().send(player, "template-saved"); }
            case 9 -> toggle(delivery, "contracts-enabled", true);
            case 12 -> { toggle(delivery, "dynamic.enabled", false); delivery.scaledRequirements.clear(); }
            case 13 -> { requestInput(player, InputMode.DYNAMIC_FACTOR, "input-dynamic-factor"); return; }
            case 19 -> { requestInput(player, InputMode.NAME_TR, "input-text"); return; }
            case 21 -> { requestInput(player, InputMode.NAME_EN, "input-text"); return; }
            case 22 -> { requestInput(player, InputMode.DESC_TR, "input-text"); return; }
            case 23 -> { requestInput(player, InputMode.DESC_EN, "input-text"); return; }
            case 25 -> { saveIcon(player, delivery); }
            case 44 -> {
                plugin.confirmations().open(player, ConfirmationMenu.Action.DELETE, delivery);
                return;
            }
            case 49 -> { editing.remove(player.getUniqueId()); plugin.adminMenu().open(player); return; }
            default -> { return; }
        }
        open(player, delivery);
    }

    private void cyclePeriod(Delivery delivery) {
        String path="deliveries."+delivery.id+".";String current=plugin.getConfig().getString(path+"period","DAILY");
        String next=current.equals("DAILY")?"WEEKLY":current.equals("WEEKLY")?"MONTHLY":current.equals("MONTHLY")?"CUSTOM":"DAILY";
        plugin.getConfig().set(path+"period",next);
        if(!next.equals("CUSTOM"))plugin.getConfig().set(path+"duration-minutes",next.equals("DAILY")?1440:next.equals("WEEKLY")?10080:43200);
        plugin.saveConfig();
    }

    private void saveRequirement(Player player, Delivery delivery) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir()) { plugin.languages().send(player, "editor-held-needed"); return; }
        requirementMaterials.put(player.getUniqueId(), held.getType());
        ItemStack requirementTemplate = held.clone(); requirementTemplate.setAmount(1); requirementItemTemplates.put(player.getUniqueId(), requirementTemplate);
        requestInput(player, InputMode.REQUIREMENT_AMOUNT, "input-requirement-amount", "%material%", held.getType().name());
    }

    private void saveReward(Player player, Delivery delivery) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir()) { plugin.languages().send(player, "editor-held-needed"); return; }
        String path = "deliveries." + delivery.id + ".rewards.items";
        List<?> existing = plugin.getConfig().getList(path, new ArrayList<>());
        List<Object> rewards = new ArrayList<>(existing);
        rewards.add(held.clone());
        plugin.getConfig().set(path, rewards);
        plugin.saveConfig();
        plugin.languages().send(player, "editor-reward-saved");
    }

    private void changeDuration(Delivery delivery, int difference) {
        String path = "deliveries." + delivery.id + ".duration-minutes";
        long current = plugin.getConfig().getLong(path, 60);
        plugin.getConfig().set(path, Math.max(5, current + difference));
        plugin.saveConfig();
    }

    private void addCurrentTime(Player player, Delivery delivery) {
        String path = "deliveries." + delivery.id + ".times";
        List<String> times = new ArrayList<>(plugin.getConfig().getStringList(path));
        ZoneId zone;
        try { zone = ZoneId.of(plugin.getConfig().getString("timezone", "Europe/Istanbul")); }
        catch (Exception ignored) { zone = ZoneId.of("Europe/Istanbul"); }
        String time = LocalTime.now(zone).format(DateTimeFormatter.ofPattern("HH:mm"));
        if (!times.contains(time)) times.add(time);
        plugin.getConfig().set(path, times);
        plugin.saveConfig();
        plugin.languages().send(player, "editor-time-saved", "%time%", time);
    }

    private void requestInput(Player player, InputMode mode, String message, String... replacements) {
        inputs.put(player.getUniqueId(), mode);
        player.closeInventory();
        plugin.languages().send(player, message, replacements);
    }

    @SuppressWarnings("deprecation")
    @EventHandler
    public void onChat(AsyncPlayerChatEvent event) {
        InputMode mode = inputs.remove(event.getPlayer().getUniqueId());
        if (mode == null) return;
        event.setCancelled(true);
        String value = event.getMessage().trim();
        Bukkit.getScheduler().runTask(plugin, () -> applyInput(event.getPlayer(), mode, value));
    }

    private void applyInput(Player player, InputMode mode, String value) {
        String id = editing.get(player.getUniqueId());
        Delivery delivery = plugin.deliveries().all().stream().filter(item -> item.id.equals(id)).findFirst().orElse(null);
        if (delivery == null) return;
        if (value.equalsIgnoreCase("iptal") || value.equalsIgnoreCase("cancel")) {
            requirementMaterials.remove(player.getUniqueId());
            plugin.languages().send(player, "input-cancelled");
            open(player, delivery);
            return;
        }
        try {
            switch (mode) {
                case TIME -> {
                    LocalTime.parse(value, DateTimeFormatter.ofPattern("HH:mm"));
                    String path = "deliveries." + id + ".times";
                    List<String> times = new ArrayList<>(plugin.getConfig().getStringList(path));
                    if (!times.contains(value)) times.add(value);
                    plugin.getConfig().set(path, times);
                }
                case XP -> plugin.getConfig().set("deliveries." + id + ".rewards.experience", Math.max(0, Integer.parseInt(value)));
                case COMMAND -> {
                    String path = "deliveries." + id + ".rewards.commands";
                    List<String> commands = new ArrayList<>(plugin.getConfig().getStringList(path));
                    commands.add(value.startsWith("/") ? value.substring(1) : value);
                    plugin.getConfig().set(path, commands);
                }
                case DURATION -> plugin.getConfig().set("deliveries." + id + ".duration-minutes", Math.max(5, DurationText.parseMinutes(value)));
                case REQUIREMENT_AMOUNT -> {
                    Material material = requirementMaterials.remove(player.getUniqueId());
                    int amount = Integer.parseInt(value);
                    if (material == null || amount <= 0) throw new IllegalArgumentException();
                    delivery.requirements.put(material, amount);
                    plugin.getConfig().set("deliveries." + id + ".requirements." + material.name(), amount);
                    ItemStack template = requirementItemTemplates.remove(player.getUniqueId());
                    if (template == null) template = new ItemStack(material);
                    delivery.requirementItems.put(material, template);
                    plugin.deliveries().requirementsChanged(delivery);
                    plugin.getConfig().set("deliveries." + id + ".requirement-items." + material.name(), template);
                    plugin.getConfig().set("deliveries." + id + ".contribution-points." + material.name(),plugin.getConfig().getInt("deliveries."+id+".contribution-points."+material.name(),1));
                    requirementMaterials.put(player.getUniqueId(),material);
                    plugin.languages().send(player, "editor-requirement-saved", "%amount%", Integer.toString(amount), "%material%", material.name());
                }
                case REQUIREMENT_POINTS -> {Material material=requirementMaterials.remove(player.getUniqueId());int points=Integer.parseInt(value);if(material==null||points<0)throw new IllegalArgumentException();plugin.getConfig().set("deliveries."+id+".contribution-points."+material.name(),points);}
                case RANDOM_CHANCE -> {
                    double chance = Double.parseDouble(value.replace(',', '.'));
                    ItemStack item = randomRewardItems.remove(player.getUniqueId());
                    if (item == null || chance < 0 || chance > 100) throw new IllegalArgumentException();
                    String path = "deliveries." + id + ".rewards.random-items";
                    List<Map<?, ?>> current = new ArrayList<>(plugin.getConfig().getMapList(path));
                    Map<String, Object> entry = new LinkedHashMap<>(); entry.put("chance", chance); entry.put("item", item);
                    current.add(entry); plugin.getConfig().set(path, current);
                }
                case MONEY -> plugin.getConfig().set("deliveries." + id + ".rewards.money", Math.max(0, Double.parseDouble(value.replace(',', '.'))));
                case DYNAMIC_FACTOR -> { plugin.getConfig().set("deliveries." + id + ".dynamic.per-member-factor", Math.max(0, Double.parseDouble(value.replace(',', '.')))); delivery.scaledRequirements.clear(); }
                case NAME_TR -> plugin.getConfig().set("deliveries." + id + ".name.tr", value);
                case NAME_EN -> plugin.getConfig().set("deliveries." + id + ".name.en", value);
                case DESC_TR -> plugin.getConfig().set("deliveries." + id + ".description.tr", value);
                case DESC_EN -> plugin.getConfig().set("deliveries." + id + ".description.en", value);
            }
            plugin.saveConfig();
            plugin.languages().send(player, "input-saved");
            if(mode==InputMode.REQUIREMENT_AMOUNT){requestInput(player,InputMode.REQUIREMENT_POINTS,"input-requirement-points");return;}
        } catch (Exception ignored) { plugin.languages().send(player, "input-invalid"); }
        open(player, delivery);
    }

    private void clear(Player player, Delivery delivery, String child) {
        plugin.getConfig().set("deliveries." + delivery.id + "." + child, child.equals("requirements") ? new LinkedHashMap<>() : new ArrayList<>());
        if (child.equals("requirements")) {
            plugin.getConfig().set("deliveries."+delivery.id+".contribution-points",null);
            delivery.requirements.clear();
            delivery.requirementItems.clear();
            plugin.getConfig().set("deliveries."+delivery.id+".requirement-items",new LinkedHashMap<>());
            plugin.deliveries().requirementsChanged(delivery);
        }
        plugin.saveConfig();
        plugin.languages().send(player, "editor-cleared");
    }

    private void toggleEnabled(Delivery delivery) {
        String path = "deliveries." + delivery.id + ".enabled";
        boolean enabled = !plugin.getConfig().getBoolean(path, true);
        plugin.getConfig().set(path, enabled);
        if (!enabled) delivery.active = false;
        plugin.saveConfig();
        plugin.dataStore().save(plugin.deliveries().all());
    }

    private void toggle(Delivery delivery, String child, boolean defaultValue) {
        String path = "deliveries." + delivery.id + "." + child; plugin.getConfig().set(path, !plugin.getConfig().getBoolean(path, defaultValue)); plugin.saveConfig();
    }

    private void saveRandomReward(Player player) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir()) { plugin.languages().send(player, "editor-held-needed"); return; }
        randomRewardItems.put(player.getUniqueId(), held.clone());
        requestInput(player, InputMode.RANDOM_CHANCE, "input-random-chance");
    }

    private void saveIcon(Player player, Delivery delivery) {
        ItemStack held = player.getInventory().getItemInMainHand(); if (held.getType().isAir()) { plugin.languages().send(player, "editor-held-needed"); return; }
        ItemStack icon = held.clone(); icon.setAmount(1); plugin.getConfig().set("deliveries." + delivery.id + ".icon", icon); plugin.saveConfig(); plugin.languages().send(player, "input-saved");
    }
}
