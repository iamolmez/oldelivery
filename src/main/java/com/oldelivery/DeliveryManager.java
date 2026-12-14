package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class DeliveryManager {
    private final OlDeliveryPlugin plugin;
    private final Map<String, Delivery> deliveries = new LinkedHashMap<>();
    private final Set<String> startedSlots = new HashSet<>();
    private final Set<String> announcedSlots = new HashSet<>();
    private final Set<String> rewarded = new HashSet<>();
    private String lastEmergencyMinute = "";
    private ZoneId zone;

    public DeliveryManager(OlDeliveryPlugin plugin) {
        this.plugin = plugin;
        ZoneId configured;
        try { configured = ZoneId.of(plugin.getConfig().getString("timezone", "Europe/Istanbul")); }
        catch (Exception ignored) { configured = ZoneId.of("Europe/Istanbul"); }
        zone = configured;
        load();
    }

    private void load() {
        ConfigurationSection root = plugin.getConfig().getConfigurationSection("deliveries");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(id);
            if (section == null) continue;
            Delivery.Type type;
            try { type = Delivery.Type.valueOf(section.getString("type", "SHARED").toUpperCase(Locale.ROOT)); }
            catch (Exception ignored) { type = Delivery.Type.SHARED; }
            Map<Material, Integer> requirements = new LinkedHashMap<>();
            ConfigurationSection req = section.getConfigurationSection("requirements");
            if (req != null) for (String key : req.getKeys(false)) {
                Material material = Material.matchMaterial(key);
                if (material != null && req.getInt(key) > 0) requirements.put(material, req.getInt(key));
            }
            deliveries.put(id, new Delivery(id, type, requirements));
            Delivery loaded = deliveries.get(id);
            if (loaded != null) {
                ConfigurationSection custom = section.getConfigurationSection("requirement-items");
                if (custom != null) for (String key : custom.getKeys(false)) {
                    Material material = Material.matchMaterial(key); ItemStack item = custom.getItemStack(key);
                    if (material != null && item != null) { item.setAmount(1); loaded.requirementItems.put(material, item); }
                }
            }
        }
    }

    public void tick() {
        ZonedDateTime now = ZonedDateTime.now(zone).withSecond(0).withNano(0);
        String date = now.toLocalDate().toString();
        for (Delivery delivery : deliveries.values()) {
            if (!plugin.getConfig().getBoolean("deliveries." + delivery.id + ".enabled", true)) continue;
            if (delivery.active && delivery.endsAt != null && Instant.now().isAfter(delivery.endsAt)) expire(delivery);
            List<String> times = plugin.getConfig().getStringList("deliveries." + delivery.id + ".times");
            List<String> days = plugin.getConfig().getStringList("deliveries." + delivery.id + ".days");
            if (!days.isEmpty() && days.stream().noneMatch(day -> day.equalsIgnoreCase(now.getDayOfWeek().name()))) continue;
            for (String configured : times) {
                try {
                    LocalTime time = LocalTime.parse(configured, DateTimeFormatter.ofPattern("HH:mm"));
                    String slot = delivery.id + ":" + date + ":" + configured;
                    long until = Duration.between(now.toLocalDateTime(), LocalDateTime.of(now.toLocalDate(), time)).toMinutes();
                    if (plugin.getConfig().getIntegerList("announce-before-minutes").contains((int) until)) {
                        String announcement = slot + ":" + until;
                        if (announcedSlots.add(announcement)) for (Player player : Bukkit.getOnlinePlayers())
                            plugin.languages().send(player, "upcoming", "%name%", displayName(delivery, player), "%minutes%", DurationText.format(until,plugin.languages().language(player)));
                    }
                    if (!delivery.active && now.toLocalTime().equals(time) && startedSlots.add(slot) && !start(delivery))
                        plugin.getLogger().warning("Delivery '" + delivery.id + "' could not start: " + startProblem(delivery));
                } catch (Exception ignored) { }
            }
        }
        startedSlots.removeIf(slot -> !slot.contains(date));
        announcedSlots.removeIf(slot -> !slot.contains(date));
        tryEmergency(now);
    }

    public boolean start(Delivery delivery) {
        if (delivery == null || delivery.active || !plugin.getConfig().getBoolean("deliveries." + delivery.id + ".enabled", true) || !canStart(delivery)) return false;
        delivery.active = true;
        delivery.emergency = false;
        delivery.testMode = false;
        delivery.sharedProgress.replaceAll((m, v) -> 0);
        delivery.personalProgress.clear();
        delivery.contributions.clear();
        delivery.completedPlayers.clear();
        delivery.groupContributions.clear();
        delivery.acceptedGroups.clear();
        delivery.winningTown = null;
        delivery.scaledRequirements.clear();
        if (seasonEnabled(delivery)) delivery.seasonNumber++;
        delivery.startedAt = Instant.now();
        long minutes = plugin.getConfig().getLong("deliveries." + delivery.id + ".duration-minutes", 60);
        boolean unlimited = period(delivery).equals("UNLIMITED");
        delivery.endsAt = unlimited ? null : Instant.now().plus(Duration.ofMinutes(minutes));
        plugin.dataStore().save(deliveries.values());
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (delivery.type == Delivery.Type.TOWN) {
                if (progressKey(player, delivery) != null) plugin.languages().send(player, "started-town", "%name%", displayName(delivery, player), "%minutes%", durationText(delivery, player));
            } else plugin.languages().send(player, "started", "%name%", displayName(delivery, player), "%minutes%", durationText(delivery, player));
        }
        return true;
    }

    public boolean startTest(Delivery delivery) {
        if (!start(delivery)) return false;
        delivery.testMode = true;
        plugin.dataStore().save(deliveries.values());
        return true;
    }

    public boolean canStart(Delivery delivery) {
        return startProblemCode(delivery) == DeliveryStartRules.Problem.NONE;
    }

    public String startProblem(Delivery delivery) {
        return switch (startProblemCode(delivery)) {
            case NO_REQUIREMENTS -> "no requirements configured";
            case TOWNY_UNAVAILABLE -> "Towny is unavailable";
            case NONE -> "unknown validation error";
        };
    }

    public String startProblemMessage(Delivery delivery) {
        boolean active=delivery!=null&&delivery.active;
        boolean enabled=delivery!=null&&plugin.getConfig().getBoolean("deliveries."+delivery.id+".enabled",true);
        return DeliveryStartRules.messageKey(active,enabled,startProblemCode(delivery));
    }

    private DeliveryStartRules.Problem startProblemCode(Delivery delivery) {
        synchronizeRequirements(delivery);
        return DeliveryStartRules.validate(delivery == null ? 0 : delivery.requirements.size(),
                delivery != null && delivery.type == Delivery.Type.TOWN, plugin.towny().available());
    }

    void synchronizeRequirements(Delivery delivery) {
        if (delivery == null) return;
        ConfigurationSection section=plugin.getConfig().getConfigurationSection("deliveries."+delivery.id+".requirements");
        if (section == null) return;
        Map<Material,Integer> configured=new LinkedHashMap<>();
        for(String key:section.getKeys(false)){
            Material material=Material.matchMaterial(key);int amount=section.getInt(key,0);
            if(material!=null&&amount>0)configured.put(material,amount);
        }
        if(configured.equals(delivery.requirements))return;
        delivery.requirements.clear();delivery.requirements.putAll(configured);
        delivery.sharedProgress.keySet().retainAll(configured.keySet());
        configured.keySet().forEach(material->delivery.sharedProgress.putIfAbsent(material,0));
        for(Map<Material,Integer> progress:delivery.personalProgress.values()){
            progress.keySet().retainAll(configured.keySet());
            configured.keySet().forEach(material->progress.putIfAbsent(material,0));
        }
        delivery.requirementItems.keySet().retainAll(configured.keySet());
        ConfigurationSection custom=plugin.getConfig().getConfigurationSection("deliveries."+delivery.id+".requirement-items");
        if(custom!=null)for(String key:custom.getKeys(false)){
            Material material=Material.matchMaterial(key);ItemStack item=custom.getItemStack(key);
            if(material!=null&&configured.containsKey(material)&&item!=null){ItemStack template=item.clone();template.setAmount(1);delivery.requirementItems.put(material,template);}
        }
        delivery.scaledRequirements.clear();
    }

    void requirementsChanged(Delivery delivery){
        if(delivery==null)return;
        delivery.sharedProgress.keySet().retainAll(delivery.requirements.keySet());
        delivery.requirements.keySet().forEach(material->delivery.sharedProgress.putIfAbsent(material,0));
        for(Map<Material,Integer> progress:delivery.personalProgress.values()){
            progress.keySet().retainAll(delivery.requirements.keySet());
            delivery.requirements.keySet().forEach(material->progress.putIfAbsent(material,0));
        }
        delivery.requirementItems.keySet().retainAll(delivery.requirements.keySet());
        delivery.scaledRequirements.clear();
    }

    public boolean stopIfInvalid(Delivery delivery) {
        if (delivery == null || !delivery.active || canStart(delivery)) return false;
        delivery.active = false;
        delivery.endsAt = null;
        plugin.dataStore().save(deliveries.values());
        return true;
    }

    private void tryEmergency(ZonedDateTime now) {
        if (!plugin.feature("emergency-deliveries")) return;
        String minute = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm"));
        if (minute.equals(lastEmergencyMinute)) return;
        lastEmergencyMinute = minute;
        if (!active().isEmpty() || Math.random() > plugin.getConfig().getDouble("emergency.chance-per-minute", 0.02)) return;
        List<Delivery> candidates = deliveries.values().stream()
                .filter(delivery -> plugin.getConfig().getBoolean("deliveries." + delivery.id + ".enabled", true))
                .filter(delivery -> !competition(delivery) && !seasonEnabled(delivery))
                .filter(delivery -> !delivery.requirements.isEmpty()).toList();
        if (candidates.isEmpty()) return;
        Delivery delivery = candidates.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(candidates.size()));
        if (!start(delivery)) return;
        long minutes = plugin.getConfig().getLong("emergency.duration-minutes", 15);
        delivery.emergency = true;
        delivery.endsAt = Instant.now().plus(Duration.ofMinutes(minutes));
        plugin.dataStore().save(deliveries.values());
        for (Player player : Bukkit.getOnlinePlayers()) plugin.languages().send(player, "emergency-started", "%name%", displayName(delivery, player), "%minutes%", DurationText.format(minutes,plugin.languages().language(player)));
    }

    private void expire(Delivery delivery) {
        delivery.active = false;
        boolean competition = competition(delivery);
        if (competition) finishCompetition(delivery);
        if (plugin.feature("history")) plugin.dataStore().recordHistory(delivery.id, competition && !delivery.contributions.isEmpty());
        plugin.dataStore().save(deliveries.values());
        for (Player player : Bukkit.getOnlinePlayers()) plugin.languages().send(player, "expired", "%name%", displayName(delivery, player));
        if (SeasonRules.shouldAutoRenew(seasonEnabled(delivery),plugin.getConfig().getBoolean("deliveries." + delivery.id + ".season.auto-renew", true),
                period(delivery).equals("UNLIMITED"),plugin.getConfig().getBoolean("deliveries." + delivery.id + ".enabled", true))) start(delivery);
    }

    public boolean endSeason(Delivery delivery){if(delivery==null||!delivery.active)return false;expire(delivery);return true;}
    public boolean stop(Delivery delivery){if(delivery==null||!delivery.active)return false;delivery.active=false;delivery.endsAt=null;delivery.emergency=false;delivery.testMode=false;plugin.dataStore().save(deliveries.values());return true;}

    public List<Delivery> active() { return deliveries.values().stream().filter(d -> d.active).toList(); }
    public List<Delivery> active(Player player) {
        return deliveries.values().stream().filter(d -> d.active)
                .filter(d -> {
                    UUID key = progressKey(player, d);
                    return key != null && (competition(d) || d.type == Delivery.Type.SHARED || !d.completedBy(key));
                }).toList();
    }
    public Collection<Delivery> all() { return deliveries.values(); }
    public Delivery find(String id) { if(id==null)return null;Delivery exact=deliveries.get(id);return exact!=null?exact:deliveries.values().stream().filter(value->value.id.equalsIgnoreCase(id)).findFirst().orElse(null); }
    public String displayName(Delivery delivery, org.bukkit.command.CommandSender viewer) {
        String language = plugin.languages().language(viewer); return plugin.getConfig().getString("deliveries." + delivery.id + ".name." + language, delivery.id);
    }
    public String description(Delivery delivery, org.bukkit.command.CommandSender viewer) {
        String language = plugin.languages().language(viewer); return plugin.getConfig().getString("deliveries." + delivery.id + ".description." + language, "");
    }

    public Delivery create(Material firstMaterial, int amount) {
        Delivery delivery = createEmpty();
        delivery.requirements.put(firstMaterial, Math.max(1, amount));
        delivery.sharedProgress.put(firstMaterial, 0);
        plugin.getConfig().set("deliveries." + delivery.id + ".requirements." + firstMaterial.name(), Math.max(1, amount));
        plugin.getConfig().set("deliveries." + delivery.id + ".contribution-points." + firstMaterial.name(), 1);
        plugin.saveConfig();
        return delivery;
    }

    public Delivery createEmpty() {
        String id = "delivery_" + System.currentTimeMillis();
        Map<Material, Integer> requirements = new LinkedHashMap<>();
        Delivery delivery = new Delivery(id, Delivery.Type.SHARED, requirements);
        deliveries.put(id, delivery);
        String base = "deliveries." + id + ".";
        plugin.getConfig().set(base + "enabled", true);
        plugin.getConfig().set(base + "type", "SHARED");
        plugin.getConfig().set(base + "times", List.of());
        plugin.getConfig().set(base + "days", List.of());
        plugin.getConfig().set(base + "duration-minutes", 1440);
        plugin.getConfig().set(base + "period", "DAILY");
        plugin.getConfig().set(base + "season.enabled", false);
        plugin.getConfig().set(base + "season.auto-renew", true);
        plugin.getConfig().set(base + "competition.enabled", false);
        plugin.getConfig().set(base + "competition.rank-rewards.1.commands", List.of());
        plugin.getConfig().set(base + "competition.rank-rewards.2.commands", List.of());
        plugin.getConfig().set(base + "competition.rank-rewards.3.commands", List.of());
        plugin.getConfig().set(base + "rewards.experience", 0);
        plugin.getConfig().set(base + "rewards.commands", List.of());
        plugin.getConfig().set(base + "rewards.items", List.of());
        plugin.saveConfig();
        return delivery;
    }

    public Delivery cloneDelivery(Delivery source) {
        String id = source.id + "_copy_" + System.currentTimeMillis();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("deliveries." + source.id);
        plugin.getConfig().set("deliveries." + id, section == null ? Map.of() : section.getValues(false));
        plugin.saveConfig();
        Delivery clone = new Delivery(id, source.type, new LinkedHashMap<>(source.requirements));
        source.requirementItems.forEach((material, item) -> clone.requirementItems.put(material, item.clone()));
        deliveries.put(id, clone);
        return clone;
    }

    public Delivery createFromTemplate(String templateId, Map<String, Object> values) {
        String id = templateId + "_" + System.currentTimeMillis();
        plugin.getConfig().set("deliveries." + id, values);
        plugin.getConfig().set("deliveries." + id + ".enabled", true);
        plugin.saveConfig();
        Delivery.Type type;
        try { type = Delivery.Type.valueOf(plugin.getConfig().getString("deliveries." + id + ".type", "SHARED")); }
        catch (Exception ignored) { type = Delivery.Type.SHARED; }
        Map<Material, Integer> requirements = new LinkedHashMap<>();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("deliveries." + id + ".requirements");
        if (section != null) for (String key : section.getKeys(false)) {
            Material material = Material.matchMaterial(key); if (material != null) requirements.put(material, section.getInt(key));
        }
        Delivery delivery = new Delivery(id, type, requirements);
        ConfigurationSection custom = plugin.getConfig().getConfigurationSection("deliveries." + id + ".requirement-items");
        if (custom != null) for (String key : custom.getKeys(false)) {
            Material material = Material.matchMaterial(key); ItemStack item = custom.getItemStack(key);
            if (material != null && item != null) { item.setAmount(1); delivery.requirementItems.put(material, item); }
        }
        deliveries.put(id, delivery); return delivery;
    }

    public void setZone(String value) { this.zone = ZoneId.of(value); }

    public void delete(Delivery delivery) {
        deliveries.remove(delivery.id);
        plugin.getConfig().set("deliveries." + delivery.id, null);
        plugin.saveConfig();
        plugin.dataStore().save(deliveries.values());
    }

    public void toggleType(Delivery delivery) {
        delivery.type = switch (delivery.type) {
            case SHARED -> Delivery.Type.PERSONAL;
            case PERSONAL -> plugin.towny().available() ? Delivery.Type.TOWN : Delivery.Type.SHARED;
            case TOWN -> Delivery.Type.SHARED;
        };
        plugin.getConfig().set("deliveries." + delivery.id + ".type", delivery.type.name());
        plugin.saveConfig();
    }

    public synchronized int deliver(Player player, Delivery delivery, Material material) {
        UUID progressKey = progressKey(player, delivery);
        if (progressKey == null) { plugin.languages().send(player, "no-town"); return 0; }
        if (delivery.type == Delivery.Type.TOWN && plugin.getConfig().getBoolean("deliveries." + delivery.id + ".contracts-enabled", true)
                && !delivery.acceptedGroups.contains(progressKey)) {
            plugin.languages().send(player, "contract-required"); return 0;
        }
        if (!delivery.active || !delivery.requirements.containsKey(material) || delivery.completedBy(progressKey)) return 0;
        Map<Material, Integer> progress = delivery.progress(progressKey);
        boolean competition = competition(delivery);
        int missing = competition ? Integer.MAX_VALUE : targets(delivery, player, progressKey).getOrDefault(material, 0) - progress.getOrDefault(material, 0);
        int available = count(player, delivery, material);
        int amount = Math.min(missing, available);
        if (amount <= 0) return 0;
        remove(player, delivery, material, amount);
        progress.merge(material, amount, (left, right) -> left > Integer.MAX_VALUE - right ? Integer.MAX_VALUE : left + right);
        int pointValue = Math.max(0, plugin.getConfig().getInt("deliveries." + delivery.id + ".contribution-points." + material.name(), 1));
        int points = (int)Math.min(Integer.MAX_VALUE, (long)amount * pointValue);
        delivery.contributions.merge(player.getUniqueId(), points, (left, right) -> left > Integer.MAX_VALUE - right ? Integer.MAX_VALUE : left + right);
        if (delivery.type == Delivery.Type.TOWN)
            delivery.groupContributions.computeIfAbsent(progressKey, ignored -> new LinkedHashMap<>()).merge(player.getUniqueId(), points, (left, right) -> left > Integer.MAX_VALUE - right ? Integer.MAX_VALUE : left + right);
        if (delivery.type == Delivery.Type.TOWN) {
            TownyIntegration.TownRef town = plugin.towny().town(player);
            if (town != null) plugin.dataStore().addTownContribution(town.id(), town.name(), points);
        }
        plugin.feedback().delivered(player, delivery, material, amount);
        plugin.dataStore().addContribution(player.getUniqueId(), player.getName(), points);
        plugin.dataStore().checkPeriodRewards(player);
        plugin.dataStore().save(deliveries.values());
        if (!competition && completeFor(delivery, player, progressKey)) complete(player, delivery, progressKey);
        return amount;
    }

    public boolean competition(Delivery delivery) { return plugin.getConfig().getBoolean("deliveries." + delivery.id + ".competition.enabled", false); }
    public boolean seasonEnabled(Delivery delivery) { return plugin.getConfig().getBoolean("deliveries." + delivery.id + ".season.enabled", false); }
    public String period(Delivery delivery) { return plugin.getConfig().getString("deliveries." + delivery.id + ".period", "DAILY").toUpperCase(Locale.ROOT); }
    public String durationText(Delivery delivery, Player player) {
        if (delivery.endsAt == null) return plugin.languages().text(player, "duration-unlimited");
        long minutes = Math.max(0, Duration.between(Instant.now(), delivery.endsAt).toMinutes());
        return DurationText.format(minutes, plugin.languages().language(player));
    }

    private void finishCompetition(Delivery delivery) {
        List<Map.Entry<UUID, Integer>> ranking = delivery.contributions.entrySet().stream()
                .sorted(Map.Entry.<UUID, Integer>comparingByValue().reversed().thenComparing(entry -> entry.getKey().toString())).toList();
        for (int index = 0; index < Math.min(3, ranking.size()); index++) {
            int rank = index + 1; Map.Entry<UUID, Integer> winner = ranking.get(index);
            String rewardIdentity=delivery.id+":"+delivery.startedAt+":"+rank+":"+winner.getKey();
            String rewardKey=java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(rewardIdentity.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            if(!plugin.dataStore().claimRewardOnce("competition-"+rewardKey))continue;
            String name = plugin.dataStore().playerName(winner.getKey());
            String path = "deliveries." + delivery.id + ".competition.rank-rewards." + rank + ".commands";
            for (String command : plugin.getConfig().getStringList(path)) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command
                    .replace("%player%", name).replace("%rank%", Integer.toString(rank)).replace("%points%", Integer.toString(winner.getValue())).replace("%delivery%", delivery.id));
            Player online = Bukkit.getPlayer(winner.getKey());
            if (online != null) plugin.languages().send(online, "competition-rank-reward", "%name%", displayName(delivery, online), "%rank%", Integer.toString(rank), "%points%", Integer.toString(winner.getValue()));
        }
    }

    private void complete(Player player, Delivery delivery, UUID progressKey) {
        if (delivery.type == Delivery.Type.SHARED) {
            delivery.active = false;
            if (plugin.feature("history")) plugin.dataStore().recordHistory(delivery.id, true);
            for (UUID uuid : delivery.contributions.keySet()) {
                Player contributor = Bukkit.getPlayer(uuid);
                if (contributor != null) reward(contributor, delivery);
                else plugin.dataStore().addPending(uuid, delivery.id);
            }
            plugin.dataStore().save(deliveries.values());
            for (Player online : Bukkit.getOnlinePlayers()) plugin.languages().send(online, "completed", "%name%", displayName(delivery, online));
        } else if (delivery.type == Delivery.Type.PERSONAL) {
            delivery.completedPlayers.add(progressKey);
            plugin.dataStore().save(deliveries.values());
            reward(player, delivery);
            plugin.languages().send(player, "personal-completed");
        } else {
            delivery.completedPlayers.add(progressKey);
            Map<UUID, Integer> contributors = delivery.groupContributions.getOrDefault(progressKey, Map.of());
            for (UUID uuid : contributors.keySet()) {
                Player contributor = Bukkit.getPlayer(uuid);
                if (contributor != null) reward(contributor, delivery); else plugin.dataStore().addPending(uuid, delivery.id);
            }
            plugin.dataStore().save(deliveries.values());
            TownyIntegration.TownRef town = plugin.towny().town(player);
            if (town != null) {
                int level = plugin.dataStore().addTownCompletion(town.id(), town.name());
                plugin.towny().deposit(player, plugin.getConfig().getDouble("towny.bank-reward", 1000));
                for (Player online : Bukkit.getOnlinePlayers()) plugin.languages().send(online, "town-level-up", "%town%", town.name(), "%level%", Integer.toString(level));
                if (delivery.winningTown == null) {
                    delivery.winningTown = town.id();
                    plugin.towny().deposit(player, plugin.getConfig().getDouble("towny.competition-bonus", 500));
                    for (Player online : Bukkit.getOnlinePlayers()) plugin.languages().send(online, "town-competition-winner", "%town%", town.name());
                }
            }
            for (Player online : Bukkit.getOnlinePlayers()) plugin.languages().send(online, "town-delivery-completed", "%town%", town == null ? "?" : town.name(), "%name%", displayName(delivery, online));
        }
    }

    public Map<Material, Integer> progress(Delivery delivery, Player player) {
        UUID key = progressKey(player, delivery);
        return key == null ? Map.of() : delivery.progress(key);
    }

    public int target(Delivery delivery, Player player, Material material) {
        UUID key = progressKey(player, delivery); return key == null ? delivery.requirements.getOrDefault(material, 0) : targets(delivery, player, key).getOrDefault(material, 0);
    }

    private Map<Material, Integer> targets(Delivery delivery, Player player, UUID progressKey) {
        if (!plugin.getConfig().getBoolean("deliveries." + delivery.id + ".dynamic.enabled", false)) return delivery.requirements;
        UUID owner = delivery.type == Delivery.Type.SHARED ? new UUID(0, 0) : progressKey;
        return delivery.scaledRequirements.computeIfAbsent(owner, ignored -> {
            int population = delivery.type == Delivery.Type.TOWN ? Math.max(1, plugin.towny().residentCount(player)) : delivery.type == Delivery.Type.SHARED ? Math.max(1, Bukkit.getOnlinePlayers().size()) : 1;
            double factor = plugin.getConfig().getDouble("deliveries." + delivery.id + ".dynamic.per-member-factor", 0.25);
            double multiplier = Math.max(1, 1 + (population - 1) * factor);
            Map<Material, Integer> scaled = new LinkedHashMap<>(); delivery.requirements.forEach((material, amount) -> scaled.put(material, Math.max(1, (int) Math.ceil(amount * multiplier)))); return scaled;
        });
    }

    private boolean completeFor(Delivery delivery, Player player, UUID key) {
        Map<Material, Integer> progress = delivery.progress(key); return targets(delivery, player, key).entrySet().stream().allMatch(entry -> progress.getOrDefault(entry.getKey(), 0) >= entry.getValue());
    }

    public UUID progressKey(Player player, Delivery delivery) {
        if (delivery.type == Delivery.Type.SHARED || delivery.type == Delivery.Type.PERSONAL) return player.getUniqueId();
        TownyIntegration.TownRef town = plugin.towny().town(player);
        return town == null ? null : town.id();
    }

    public boolean acceptTownContract(Player player, Delivery delivery) {
        if (delivery.type != Delivery.Type.TOWN || !delivery.active) return false;
        TownyIntegration.TownRef town = plugin.towny().town(player);
        if (town == null) { plugin.languages().send(player, "no-town"); return false; }
        if (!plugin.towny().isMayor(player)) { plugin.languages().send(player, "town-contract-mayor-only"); return false; }
        if (delivery.acceptedGroups.add(town.id())) {
            plugin.dataStore().save(deliveries.values());
            plugin.notifications().notifyTownContract(player, delivery, town);
        }
        plugin.languages().send(player, "town-contract-accepted"); return true;
    }

    private void reward(Player player, Delivery delivery) {
        if (delivery.testMode) { plugin.languages().send(player, "test-no-reward"); return; }
        String key = delivery.id + ":" + delivery.startedAt + ":" + player.getUniqueId();
        String safeKey = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(key.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        if (!rewarded.add(key) || !plugin.dataStore().claimRewardOnce(safeKey)) return;
        String path = "deliveries." + delivery.id + ".rewards.";
        int experience = plugin.getConfig().getInt(path + "experience", 0);
        if (plugin.feature("contribution-rewards") && delivery.type != Delivery.Type.PERSONAL && experience > 0) {
            Map<UUID, Integer> relevant = delivery.contributions;
            if (delivery.type == Delivery.Type.TOWN) {
                TownyIntegration.TownRef town = plugin.towny().town(player);
                if (town != null) relevant = delivery.groupContributions.getOrDefault(town.id(), Map.of());
            }
            int total = relevant.values().stream().mapToInt(Integer::intValue).sum();
            double ratio = total == 0 ? 0 : (double) relevant.getOrDefault(player.getUniqueId(), 0) / total;
            experience += (int) Math.round(experience * ratio * plugin.getConfig().getDouble("contribution-rewards.bonus-xp-multiplier", 1.0));
        }
        if (plugin.feature("weekly-streaks")) {
            int streak = plugin.dataStore().advanceWeeklyStreak(player.getUniqueId());
            int bonus = streak * plugin.getConfig().getInt("weekly-streak.bonus-xp-per-step", 25);
            experience += bonus;
            plugin.languages().send(player, "streak-bonus", "%streak%", Integer.toString(streak), "%xp%", Integer.toString(bonus));
        }
        if (experience > 0) player.giveExp(experience);
        if (plugin.feature("vault-economy")) plugin.depositMoney(player, plugin.getConfig().getDouble(path + "money", 0));
        for (String command : plugin.getConfig().getStringList(path + "commands"))
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command.replace("%player%", player.getName()));
        for (Object value : plugin.getConfig().getList(path + "items", List.of())) {
            if (!(value instanceof ItemStack item)) continue;
            Map<Integer, ItemStack> overflow = player.getInventory().addItem(item.clone());
            overflow.values().forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
        }
        if (plugin.feature("random-rewards")) giveRandomRewards(player, path);
        plugin.feedback().completed(player);
        plugin.languages().send(player, "reward-claimed");
    }

    private void giveRandomRewards(Player player, String rewardPath) {
        for (Map<?, ?> entry : plugin.getConfig().getMapList(rewardPath + "random-items")) {
            Object chanceValue = entry.get("chance");
            Object itemValue = entry.get("item");
            if (!(chanceValue instanceof Number chance) || !(itemValue instanceof ItemStack item)) continue;
            if (Math.random() * 100.0 > chance.doubleValue()) continue;
            Map<Integer, ItemStack> overflow = player.getInventory().addItem(item.clone());
            overflow.values().forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
            plugin.languages().send(player, "random-reward-won");
        }
    }

    public void claimPending(Player player) {
        for (String id : plugin.dataStore().takePending(player.getUniqueId())) {
            Delivery delivery = deliveries.get(id);
            if (delivery != null) reward(player, delivery);
        }
    }

    private int count(Player player, Delivery delivery, Material material) {
        ItemStack template = delivery.requirementItems.get(material);
        return Arrays.stream(player.getInventory().getStorageContents()).filter(Objects::nonNull)
                .filter(item -> template == null ? item.getType() == material : item.isSimilar(template)).mapToInt(ItemStack::getAmount).sum();
    }

    private void remove(Player player, Delivery delivery, Material material, int amount) {
        ItemStack template = delivery.requirementItems.get(material);
        int left = amount;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item == null || (template == null ? item.getType() != material : !item.isSimilar(template))) continue;
            int take = Math.min(left, item.getAmount());
            item.setAmount(item.getAmount() - take);
            left -= take;
            if (left == 0) break;
        }
    }
}
