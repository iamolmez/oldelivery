package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public final class OlDeliveryPlugin extends JavaPlugin {
    private final Map<String, Long> lastTaskError = new ConcurrentHashMap<>();
    private LanguageService languages;
    private DeliveryManager deliveries;
    private MenuListener menu;
    private DeliveryDetailsMenu deliveryDetails;
    private AdminMenu adminMenu;
    private NpcListener npcListener;
    private NpcService npcService;
    private DataStore dataStore;
    private EditorMenu editorMenu;
    private SettingsMenu settingsMenu;
    private FeatureMenu featureMenu;
    private StatsMenu statsMenu;
    private BossBarService bossBars;
    private EconomyService economy;
    private DeliveryExpansion expansion;
    private TownyIntegration towny;
    private CalendarMenu calendarMenu;
    private TemplateMenu templateMenu;
    private RewardMenu rewardMenu;
    private AuditLog audit;
    private TownSettingsMenu townSettings;
    private FeedbackService feedback;
    private ConfirmationMenu confirmations;
    private AdminDashboard dashboard;
    private NpcMenu npcMenu;
    private CreationWizard creationWizard;
    private NotificationService notifications;
    private ContributionPeriodMenu contributionPeriodMenu;
    private RequirementMenu requirementMenu;
    private PeriodPresetMenu periodPresetMenu;
    private SeasonMenu seasonMenu;
    private CompetitionMenu competitionMenu;
    private GuiConfig guiConfig;
    private CategoryManager categories;
    private MonthlyCalendarManager monthlyCalendar;
    private CategoryMenu categoryMenu;
    private MonthlyCalendarMenu monthlyCalendarMenu;
    private CalendarAssignmentMenu calendarAssignmentMenu;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        ConfigMigrator.migrate(this);
        languages = new LanguageService(this);
        guiConfig = new GuiConfig(this);GuiStyle.configure(guiConfig);
        deliveries = new DeliveryManager(this);
        dataStore = new DataStore(this);
        dataStore.load(deliveries.all());
        categories = new CategoryManager(this);
        monthlyCalendar = new MonthlyCalendarManager(this);
        menu = new MenuListener(this);
        deliveryDetails = new DeliveryDetailsMenu(this);
        adminMenu = new AdminMenu(this);
        editorMenu = new EditorMenu(this);
        settingsMenu = new SettingsMenu(this);
        featureMenu = new FeatureMenu(this);
        statsMenu = new StatsMenu(this);
        bossBars = new BossBarService(this);
        if (Bukkit.getPluginManager().getPlugin("Vault") != null) economy = new EconomyService(this);
        towny = new TownyIntegration(this);
        calendarMenu = new CalendarMenu(this);
        templateMenu = new TemplateMenu(this);
        rewardMenu = new RewardMenu(this);
        audit = new AuditLog(this);
        townSettings = new TownSettingsMenu(this);
        feedback = new FeedbackService(this);
        confirmations = new ConfirmationMenu(this);
        dashboard = new AdminDashboard(this);
        npcMenu = new NpcMenu(this);
        creationWizard = new CreationWizard(this);
        notifications = new NotificationService(this);
        contributionPeriodMenu = new ContributionPeriodMenu(this);
        requirementMenu = new RequirementMenu(this);
        periodPresetMenu = new PeriodPresetMenu(this);
        seasonMenu = new SeasonMenu(this);
        competitionMenu = new CompetitionMenu(this);
        categoryMenu = new CategoryMenu(this);
        monthlyCalendarMenu = new MonthlyCalendarMenu(this);
        calendarAssignmentMenu = new CalendarAssignmentMenu(this);
        npcService = new NpcService(this);
        npcListener = new NpcListener(this);
        Bukkit.getPluginManager().registerEvents(menu, this);
        Bukkit.getPluginManager().registerEvents(deliveryDetails, this);
        Bukkit.getPluginManager().registerEvents(adminMenu, this);
        Bukkit.getPluginManager().registerEvents(editorMenu, this);
        Bukkit.getPluginManager().registerEvents(settingsMenu, this);
        Bukkit.getPluginManager().registerEvents(featureMenu, this);
        Bukkit.getPluginManager().registerEvents(statsMenu, this);
        Bukkit.getPluginManager().registerEvents(calendarMenu, this);
        Bukkit.getPluginManager().registerEvents(templateMenu, this);
        Bukkit.getPluginManager().registerEvents(rewardMenu, this);
        Bukkit.getPluginManager().registerEvents(audit, this);
        Bukkit.getPluginManager().registerEvents(townSettings, this);
        Bukkit.getPluginManager().registerEvents(confirmations, this);
        Bukkit.getPluginManager().registerEvents(dashboard, this);
        Bukkit.getPluginManager().registerEvents(npcMenu, this);
        Bukkit.getPluginManager().registerEvents(creationWizard, this);
        Bukkit.getPluginManager().registerEvents(contributionPeriodMenu, this);
        Bukkit.getPluginManager().registerEvents(requirementMenu, this);
        Bukkit.getPluginManager().registerEvents(periodPresetMenu, this);
        Bukkit.getPluginManager().registerEvents(seasonMenu, this);
        Bukkit.getPluginManager().registerEvents(competitionMenu, this);
        Bukkit.getPluginManager().registerEvents(categoryMenu, this);
        Bukkit.getPluginManager().registerEvents(monthlyCalendarMenu, this);
        Bukkit.getPluginManager().registerEvents(calendarAssignmentMenu, this);
        Bukkit.getPluginManager().registerEvents(npcListener, this);
        Bukkit.getPluginManager().registerEvents(new LocalizedCommandListener(this), this);
        Bukkit.getPluginManager().registerEvents(new org.bukkit.event.Listener() {
            @org.bukkit.event.EventHandler
            public void onJoin(org.bukkit.event.player.PlayerJoinEvent event) {
                Bukkit.getScheduler().runTask(OlDeliveryPlugin.this, () -> safeRun("pending-rewards", () -> deliveries.claimPending(event.getPlayer())));
                Bukkit.getScheduler().runTaskLater(OlDeliveryPlugin.this, () -> safeRun("join-notifications", () -> notifications.notifyActiveOnJoin(event.getPlayer())), 40L);
            }
        }, this);
        DeliveryCommand deliveryCommand = new DeliveryCommand(this);
        var command = getCommand("delivery");
        if (command == null) { getLogger().severe("delivery command is missing from plugin.yml; disabling OlDelivery safely."); Bukkit.getPluginManager().disablePlugin(this); return; }
        command.setExecutor(deliveryCommand);
        command.setTabCompleter(deliveryCommand);
        scheduleSafe("delivery-tick", deliveries::tick, 20L, 20L);
        scheduleSafe("bossbar-update", bossBars::update, 20L, 20L);
        scheduleSafe("category-scheduler", categories::tick, 20L, 1200L);
        scheduleSafe("monthly-calendar", monthlyCalendar::tick, 40L, 1200L);
        Bukkit.getScheduler().runTaskLater(this, () -> safeRun("npc-spawn", npcService::spawn), 40L);
        long backupTicks = Math.max(1, getConfig().getLong("backup.interval-hours", 6)) * 60L * 60L * 20L;
        Bukkit.getScheduler().runTaskTimerAsynchronously(this, () -> safeRun("database-backup", dataStore::backup), backupTicks, backupTicks);
        Bukkit.getScheduler().runTaskLater(this, () -> safeRun("integration-refresh", this::refreshIntegrations), 1L);
    }

    private void scheduleSafe(String name, Runnable task, long delay, long period) {
        Bukkit.getScheduler().runTaskTimer(this, () -> safeRun(name, task), delay, period);
    }

    private void safeRun(String name, Runnable task) {
        if (!isEnabled()) return;
        try { task.run(); }
        catch (RuntimeException exception) {
            long now = System.currentTimeMillis();
            long cooldown = Math.max(10, Math.min(3600, getConfig().getLong("scheduler.error-log-cooldown-seconds", 60))) * 1000L;
            long last = lastTaskError.getOrDefault(name, 0L);
            if (now - last >= cooldown) {
                lastTaskError.put(name, now);
                getLogger().log(Level.SEVERE, "OlDelivery task '" + name + "' failed but was isolated and will run again.", exception);
            }
        }
    }

    public void spawnConfiguredNpc() { npcService.spawn(); }

    public void setNpcLocation(Location location) { npcService.setLocation(location); }

    public NpcService npcService() { return npcService; }

    public LanguageService languages() { return languages; }
    public DeliveryManager deliveries() { return deliveries; }
    public MenuListener menu() { return menu; }
    public DeliveryDetailsMenu deliveryDetails(){return deliveryDetails;}
    public AdminMenu adminMenu() { return adminMenu; }
    public DataStore dataStore() { return dataStore; }
    public EditorMenu editorMenu() { return editorMenu; }
    public SettingsMenu settingsMenu() { return settingsMenu; }
    public FeatureMenu featureMenu() { return featureMenu; }
    public StatsMenu statsMenu() { return statsMenu; }
    public boolean feature(String key) { return getConfig().getBoolean("features." + key, true); }
    public void depositMoney(org.bukkit.entity.Player player, double amount) { if (economy != null) economy.deposit(player, amount); }
    public TownyIntegration towny() { return towny; }
    public CalendarMenu calendarMenu() { return calendarMenu; }
    public TemplateMenu templateMenu() { return templateMenu; }
    public RewardMenu rewardMenu() { return rewardMenu; }
    public AuditLog audit() { return audit; }
    public TownSettingsMenu townSettings() { return townSettings; }
    public FeedbackService feedback() { return feedback; }
    public ConfirmationMenu confirmations() { return confirmations; }
    public AdminDashboard dashboard() { return dashboard; }
    public NpcMenu npcMenu() { return npcMenu; }
    public CreationWizard creationWizard() { return creationWizard; }
    public NotificationService notifications() { return notifications; }
    public ContributionPeriodMenu contributionPeriodMenu(){return contributionPeriodMenu;}
    public RequirementMenu requirementMenu(){return requirementMenu;}
    public PeriodPresetMenu periodPresetMenu(){return periodPresetMenu;}
    public SeasonMenu seasonMenu(){return seasonMenu;}
    public CompetitionMenu competitionMenu(){return competitionMenu;}
    public GuiConfig gui(){return guiConfig;}
    public void reloadGui(){if(guiConfig!=null)guiConfig.reload();}
    public CategoryManager categories(){return categories;}
    public MonthlyCalendarManager monthlyCalendar(){return monthlyCalendar;}
    public CategoryMenu categoryMenu(){return categoryMenu;}
    public MonthlyCalendarMenu monthlyCalendarMenu(){return monthlyCalendarMenu;}
    public CalendarAssignmentMenu calendarAssignmentMenu(){return calendarAssignmentMenu;}

    public void refreshIntegrations() {
        if (Bukkit.getPluginManager().getPlugin("Vault") != null) {
            if (economy == null) economy = new EconomyService(this); else economy.setup();
        } else economy = null;
        if (feature("placeholderapi") && Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null && expansion == null) {
            expansion = new DeliveryExpansion(this);
            expansion.register();
        }
        if (!feature("placeholderapi") && expansion != null) {
            expansion.unregister();
            expansion = null;
        }
    }

    @Override
    public void onDisable() {
        Bukkit.getScheduler().cancelTasks(this);
        if (expansion != null) { expansion.unregister(); expansion = null; }
        if (dataStore != null && deliveries != null) { dataStore.save(deliveries.all()); dataStore.close(); }
        if (bossBars != null) bossBars.close();
        if (npcService != null) npcService.shutdown();
        lastTaskError.clear();
    }
}
