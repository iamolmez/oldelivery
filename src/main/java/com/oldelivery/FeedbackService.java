package com.oldelivery;

import net.kyori.adventure.text.Component;
import org.bukkit.ChatColor;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

public final class FeedbackService {
    private final OlDeliveryPlugin plugin;
    public FeedbackService(OlDeliveryPlugin plugin) { this.plugin = plugin; }
    public void delivered(Player player, Delivery delivery, org.bukkit.Material material, int amount) {
        int target = plugin.deliveries().target(delivery, player, material);
        int current = plugin.deliveries().progress(delivery, player).getOrDefault(material, 0);
        if (plugin.feature("actionbar")) {
            String text = plugin.languages().text(player, "actionbar-delivered", "%amount%", Integer.toString(amount), "%material%", GuiStyle.pretty(material), "%remaining%", Integer.toString(Math.max(0, target-current)));
            player.sendActionBar(Component.text(ChatColor.stripColor(text)));
        }
        if (plugin.feature("sounds-particles")) {
            play(player, "feedback.delivery-sound", Sound.ENTITY_ITEM_PICKUP);
            particle(player, "feedback.delivery-particle", Particle.HAPPY_VILLAGER, 8);
        }
    }
    public void completed(Player player) {
        if (!plugin.feature("sounds-particles")) return;
        play(player, "feedback.completion-sound", Sound.UI_TOAST_CHALLENGE_COMPLETE);
        particle(player, "feedback.completion-particle", Particle.FIREWORK, 30);
    }
    private void play(Player player, String path, Sound fallback) { try { player.playSound(player.getLocation(), Sound.valueOf(plugin.getConfig().getString(path, fallback.name())), 1f, 1f); } catch(Exception ignored){ player.playSound(player.getLocation(), fallback,1f,1f); } }
    private void particle(Player player, String path, Particle fallback, int count) { try { player.getWorld().spawnParticle(Particle.valueOf(plugin.getConfig().getString(path, fallback.name())), player.getLocation().add(0,1,0), count, .4,.5,.4,.05); } catch(Exception ignored){ player.getWorld().spawnParticle(fallback,player.getLocation().add(0,1,0),count,.4,.5,.4,.05); } }
}
