package com.oldelivery;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public final class EconomyService {
    private final OlDeliveryPlugin plugin;
    private Economy economy;
    public EconomyService(OlDeliveryPlugin plugin) { this.plugin = plugin; setup(); }

    public void setup() {
        economy = null;
        if (!plugin.feature("vault-economy") || Bukkit.getPluginManager().getPlugin("Vault") == null) return;
        RegisteredServiceProvider<Economy> provider = Bukkit.getServicesManager().getRegistration(Economy.class);
        if (provider != null) economy = provider.getProvider();
    }

    public boolean available() { return economy != null; }
    public void deposit(Player player, double amount) { if (economy != null && amount > 0) economy.depositPlayer(player, amount); }
}
