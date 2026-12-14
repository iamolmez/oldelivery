package com.oldelivery;

import org.bukkit.Material;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.WeekFields;
import java.util.*;

public final class DataStore {
    private final OlDeliveryPlugin plugin;
    private final File file;
    private final File databaseFile;
    private final YamlConfiguration data;
    private Connection connection;

    public DataStore(OlDeliveryPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
        File databaseFolder = new File(plugin.getDataFolder(), "database");
        if (!databaseFolder.exists()) databaseFolder.mkdirs();
        File legacyBackups = new File(plugin.getDataFolder(), "backups");
        File newBackups = new File(databaseFolder, "backups");
        if (legacyBackups.exists() && !newBackups.exists()) {
            try { Files.move(legacyBackups.toPath(), newBackups.toPath()); }
            catch (IOException exception) { plugin.getLogger().warning("Eski yedek klasoru tasinamadi: " + exception.getMessage()); }
        }
        this.databaseFile = new File(databaseFolder, "delivery.db");
        File legacyDatabase = new File(plugin.getDataFolder(), "delivery.db");
        if (!databaseFile.exists() && legacyDatabase.exists()) {
            try { Files.move(legacyDatabase.toPath(), databaseFile.toPath()); }
            catch (IOException exception) { plugin.getLogger().warning("Eski veritabani tasinamadi: " + exception.getMessage()); }
        }
        openDatabase();
        if (connection != null && file.exists()) {
            File migrated = new File(databaseFolder, "legacy-data.yml");
            try { Files.move(file.toPath(), migrated.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
            catch (IOException exception) { plugin.getLogger().warning("Eski data.yml arsivlenemedi: " + exception.getMessage()); }
        }
    }

    private void openDatabase() {
        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection("jdbc:sqlite:" + databaseFile.getAbsolutePath());
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA journal_mode=WAL");
                statement.execute("PRAGMA synchronous=NORMAL");
                statement.execute("PRAGMA busy_timeout=5000");
                statement.executeUpdate("CREATE TABLE IF NOT EXISTS storage (id TEXT PRIMARY KEY, yaml TEXT NOT NULL)");
                try (ResultSet result = statement.executeQuery("SELECT yaml FROM storage WHERE id='main'")) {
                    if (result.next()) data.loadFromString(result.getString(1));
                    else flush();
                }
            }
        } catch (Exception exception) {
            plugin.getLogger().severe("SQLite acilamadi, YAML yedegi kullaniliyor: " + exception.getMessage());
            connection = null;
        }
    }

    public void load(Collection<Delivery> deliveries) {
        for (Delivery delivery : deliveries) {
            String base = "deliveries." + delivery.id + ".";
            delivery.active = data.getBoolean(base + "active", false);
            delivery.testMode = data.getBoolean(base + "test-mode", false);
            delivery.seasonNumber = data.getLong(base + "season-number", 0);
            String end = data.getString(base + "ends-at", "");
            try { delivery.endsAt = end.isBlank() ? null : Instant.parse(end); }
            catch (Exception ignored) { delivery.active = false; }
            String started = data.getString(base + "started-at", "");
            try { delivery.startedAt = started.isBlank() ? null : Instant.parse(started); }
            catch (Exception ignored) { delivery.startedAt = null; }
            boolean unlimited = plugin.getConfig().getString("deliveries." + delivery.id + ".period", "DAILY").equalsIgnoreCase("UNLIMITED");
            if (!unlimited && delivery.endsAt == null) delivery.active = false;
            if (!plugin.getConfig().getBoolean("deliveries." + delivery.id + ".enabled", true)) { delivery.active = false; delivery.endsAt = null; }
            loadMaterials(data.getConfigurationSection(base + "shared-progress"), delivery.sharedProgress);
            ConfigurationSection personal = data.getConfigurationSection(base + "personal-progress");
            if (personal != null) for (String uuidText : personal.getKeys(false)) {
                try {
                    Map<Material, Integer> progress = new LinkedHashMap<>();
                    delivery.requirements.keySet().forEach(material -> progress.put(material, 0));
                    loadMaterials(personal.getConfigurationSection(uuidText), progress);
                    delivery.personalProgress.put(UUID.fromString(uuidText), progress);
                } catch (IllegalArgumentException ignored) { }
            }
            ConfigurationSection contributions = data.getConfigurationSection(base + "contributions");
            if (contributions != null) for (String uuidText : contributions.getKeys(false)) {
                try { delivery.contributions.put(UUID.fromString(uuidText), contributions.getInt(uuidText)); }
                catch (IllegalArgumentException ignored) { }
            }
            for (String uuidText : data.getStringList(base + "completed-players")) {
                try { delivery.completedPlayers.add(UUID.fromString(uuidText)); }
                catch (IllegalArgumentException ignored) { }
            }
            for (String uuidText : data.getStringList(base + "accepted-groups")) {
                try { delivery.acceptedGroups.add(UUID.fromString(uuidText)); } catch (IllegalArgumentException ignored) { }
            }
            String winner = data.getString(base + "winning-town", "");
            try { delivery.winningTown = winner.isBlank() ? null : UUID.fromString(winner); } catch (IllegalArgumentException ignored) { }
            ConfigurationSection groups = data.getConfigurationSection(base + "group-contributions");
            if (groups != null) for (String groupText : groups.getKeys(false)) {
                try {
                    UUID groupId = UUID.fromString(groupText);
                    Map<UUID, Integer> group = new LinkedHashMap<>();
                    ConfigurationSection players = groups.getConfigurationSection(groupText);
                    if (players != null) for (String playerText : players.getKeys(false))
                        try { group.put(UUID.fromString(playerText), players.getInt(playerText)); } catch (IllegalArgumentException ignored) { }
                    delivery.groupContributions.put(groupId, group);
                } catch (IllegalArgumentException ignored) { }
            }
        }
    }

    private void loadMaterials(ConfigurationSection section, Map<Material, Integer> target) {
        if (section == null) return;
        for (String key : section.getKeys(false)) {
            Material material = Material.matchMaterial(key);
            if (material != null && target.containsKey(material)) target.put(material, Math.max(0, section.getInt(key)));
        }
    }

    public synchronized void save(Collection<Delivery> deliveries) {
        data.set("deliveries", null);
        for (Delivery delivery : deliveries) {
            String base = "deliveries." + delivery.id + ".";
            data.set(base + "active", delivery.active);
            data.set(base + "test-mode", delivery.testMode);
            data.set(base + "season-number", delivery.seasonNumber);
            data.set(base + "ends-at", delivery.endsAt == null ? "" : delivery.endsAt.toString());
            data.set(base + "started-at", delivery.startedAt == null ? "" : delivery.startedAt.toString());
            delivery.sharedProgress.forEach((material, amount) -> data.set(base + "shared-progress." + material.name(), amount));
            delivery.personalProgress.forEach((uuid, progress) -> progress.forEach((material, amount) ->
                    data.set(base + "personal-progress." + uuid + "." + material.name(), amount)));
            delivery.contributions.forEach((uuid, amount) -> data.set(base + "contributions." + uuid, amount));
            data.set(base + "completed-players", delivery.completedPlayers.stream().map(UUID::toString).toList());
            data.set(base + "accepted-groups", delivery.acceptedGroups.stream().map(UUID::toString).toList());
            data.set(base + "winning-town", delivery.winningTown == null ? "" : delivery.winningTown.toString());
            delivery.groupContributions.forEach((group, players) -> players.forEach((player, amount) ->
                    data.set(base + "group-contributions." + group + "." + player, amount)));
        }
        flush();
    }

    public synchronized void addPending(UUID player, String deliveryId) {
        List<String> pending = new ArrayList<>(data.getStringList("pending-rewards." + player));
        if (!pending.contains(deliveryId)) pending.add(deliveryId);
        data.set("pending-rewards." + player, pending);
        flush();
    }

    public synchronized List<String> takePending(UUID player) {
        List<String> pending = new ArrayList<>(data.getStringList("pending-rewards." + player));
        data.set("pending-rewards." + player, null);
        flush();
        return pending;
    }

    public synchronized void addContribution(UUID player, String name, int amount) {
        String base = "statistics." + player + ".";
        data.set(base + "name", name);
        data.set(base + "contribution", data.getLong(base + "contribution", 0) + amount);
        addPeriodPoints(player, "daily", LocalDate.now().toString(), amount);
        LocalDate now=LocalDate.now();addPeriodPoints(player,"weekly",now.getYear()+"-"+now.get(WeekFields.ISO.weekOfWeekBasedYear()),amount);
        addPeriodPoints(player,"monthly",YearMonth.now().toString(),amount);
        // DeliveryManager persists the full delivery snapshot immediately after this update.
    }

    private void addPeriodPoints(UUID player,String period,String key,int amount){String base="period-points."+player+"."+period+".";if(!key.equals(data.getString(base+"key"))){data.set(base+"key",key);data.set(base+"points",0);data.set(base+"claimed",false);}data.set(base+"points",data.getLong(base+"points",0)+amount);}

    public synchronized void checkPeriodRewards(Player player){
        for(String period:List.of("daily","weekly","monthly")){
            String configBase="contribution-period-rewards."+period+".";
            if(!plugin.getConfig().getBoolean(configBase+"enabled",true))continue;
            String base="period-points."+player.getUniqueId()+"."+period+".";long points=data.getLong(base+"points",0);int threshold=plugin.getConfig().getInt(configBase+"threshold",0);
            if(threshold<=0||points<threshold||data.getBoolean(base+"claimed",false))continue;
            data.set(base+"claimed",true);flush();
            for(String command:plugin.getConfig().getStringList(configBase+"commands"))Bukkit.dispatchCommand(Bukkit.getConsoleSender(),command.replace("%player%",player.getName()).replace("%points%",Long.toString(points)));
            plugin.languages().send(player,"period-reward-earned","%period%",plugin.languages().text(player,"period-"+period),"%points%",Long.toString(points));
        }
    }

    public synchronized long periodPoints(UUID player,String period){return data.getLong("period-points."+player+"."+period+".points",0);}

    public synchronized String playerName(UUID player) {
        return data.getString("statistics." + player + ".name", player.toString().substring(0, 8));
    }

    public synchronized Map<String, Long> leaderboard() {
        Map<String, Long> result = new LinkedHashMap<>();
        ConfigurationSection section = data.getConfigurationSection("statistics");
        if (section == null) return result;
        section.getKeys(false).stream()
                .map(section::getConfigurationSection).filter(Objects::nonNull)
                .sorted(Comparator.comparingLong(value -> -value.getLong("contribution", 0)))
                .limit(45).forEach(value -> result.put(value.getString("name", "Unknown"), value.getLong("contribution", 0)));
        return result;
    }

    public synchronized long contribution(UUID player) {
        return data.getLong("statistics." + player + ".contribution", 0);
    }

    public synchronized void recordHistory(String deliveryId, boolean success) {
        List<String> history = new ArrayList<>(data.getStringList("history"));
        history.add(0, Instant.now() + "|" + deliveryId + "|" + success);
        if (history.size() > 100) history = new ArrayList<>(history.subList(0, 100));
        data.set("history", history);
        flush();
    }

    public synchronized List<String> history() { return new ArrayList<>(data.getStringList("history")); }

    public synchronized int advanceWeeklyStreak(UUID player) {
        LocalDate now = LocalDate.now();
        WeekFields fields = WeekFields.ISO;
        String week = now.getYear() + "-" + now.get(fields.weekOfWeekBasedYear());
        String base = "statistics." + player + ".weekly-";
        int streak = week.equals(data.getString(base + "week")) ? data.getInt(base + "streak", 0) + 1 : 1;
        data.set(base + "week", week);
        data.set(base + "streak", streak);
        flush();
        return streak;
    }

    public synchronized int weeklyStreak(UUID player) { return data.getInt("statistics." + player + ".weekly-streak", 0); }

    public synchronized int addTownCompletion(UUID town, String name) {
        String base = "towns." + town + "."; data.set(base + "name", name);
        data.set(base + "completions", data.getInt(base + "completions", 0) + 1);
        int xp = data.getInt(base + "xp", 0) + plugin.getConfig().getInt("towny.level-xp-per-completion", 100);
        data.set(base + "xp", xp); flush();
        return 1 + xp / Math.max(1, plugin.getConfig().getInt("towny.xp-per-level", 500));
    }

    public synchronized void addTownContribution(UUID town, String name, int amount) {
        String base = "towns." + town + "."; data.set(base + "name", name);
        data.set(base + "contribution", data.getLong(base + "contribution", 0) + amount);
    }

    public synchronized Map<String, Long> townLeaderboard() {
        Map<String, Long> result = new LinkedHashMap<>(); ConfigurationSection section = data.getConfigurationSection("towns");
        if (section == null) return result;
        section.getKeys(false).stream().map(section::getConfigurationSection).filter(Objects::nonNull)
                .sorted(Comparator.comparingLong(value -> -value.getLong("contribution", 0))).limit(45)
                .forEach(value -> result.put(value.getString("name", "Unknown"), value.getLong("contribution", 0)));
        return result;
    }

    public synchronized boolean claimRewardOnce(String key) {
        if (data.getBoolean("claimed-rewards." + key, false)) return false;
        data.set("claimed-rewards." + key, true); flush(); return true;
    }

    public void backup() {
        if (connection == null || !plugin.getConfig().getBoolean("backup.enabled", true)) return;
        try {
            File folder = new File(databaseFile.getParentFile(), "backups"); Files.createDirectories(folder.toPath());
            File target = new File(folder, "delivery-" + System.currentTimeMillis() + ".db");
            try (Connection backupConnection = DriverManager.getConnection("jdbc:sqlite:" + databaseFile.getAbsolutePath());
                 Statement statement = backupConnection.createStatement()) {
                statement.execute("PRAGMA busy_timeout=5000");
                statement.execute("VACUUM INTO '" + target.getAbsolutePath().replace("'", "''") + "'");
            }
            File[] backups = folder.listFiles((dir, name) -> name.endsWith(".db"));
            if (backups != null) {
                Arrays.sort(backups, Comparator.comparingLong(File::lastModified).reversed());
                int keep = Math.max(1, plugin.getConfig().getInt("backup.keep-count", 10));
                for (int i = keep; i < backups.length; i++) Files.deleteIfExists(backups[i].toPath());
            }
        } catch (Exception exception) { plugin.getLogger().warning("Yedek olusturulamadi: " + exception.getMessage()); }
    }

    public synchronized void close() {
        flush();
        try { if (connection != null) connection.close(); } catch (Exception ignored) { }
    }

    private void flush() {
        if (connection == null) {
            try { data.save(file); } catch (IOException exception) { plugin.getLogger().severe("data.yml kaydedilemedi: " + exception.getMessage()); }
            return;
        }
        try (var statement = connection.prepareStatement("INSERT INTO storage(id,yaml) VALUES('main',?) ON CONFLICT(id) DO UPDATE SET yaml=excluded.yaml")) {
            statement.setString(1, data.saveToString()); statement.executeUpdate();
        } catch (Exception exception) { plugin.getLogger().severe("SQLite kaydi basarisiz: " + exception.getMessage()); }
    }
}
