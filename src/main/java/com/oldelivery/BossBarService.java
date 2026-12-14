package com.oldelivery;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class BossBarService {
    private final OlDeliveryPlugin plugin;
    private final Map<UUID, BossBar> bars = new HashMap<>();
    public BossBarService(OlDeliveryPlugin plugin) { this.plugin = plugin; }

    public void update() {
        for (Player player : Bukkit.getOnlinePlayers()) update(player);
        bars.keySet().removeIf(uuid -> Bukkit.getPlayer(uuid) == null);
    }

    private void update(Player player) {
        if (!plugin.feature("bossbar")) { remove(player); return; }
        Delivery delivery = plugin.deliveries().active(player).stream().findFirst().orElse(null);
        if (delivery == null) { remove(player); return; }
        int total = delivery.requirements.keySet().stream().mapToInt(material -> plugin.deliveries().target(delivery, player, material)).sum();
        int current = plugin.deliveries().progress(delivery, player).values().stream().mapToInt(Integer::intValue).sum();
        double progress;
        String title;
        if(plugin.deliveries().competition(delivery)){
            long duration=Math.max(1,plugin.getConfig().getLong("deliveries."+delivery.id+".duration-minutes",1));
            long remaining=delivery.endsAt==null?duration:Math.max(0,Duration.between(Instant.now(),delivery.endsAt).toMinutes());
            progress=delivery.endsAt==null?1:Math.max(0,Math.min(1,(double)remaining/duration));
            title=plugin.languages().text(player,"bossbar-competition","%name%",plugin.deliveries().displayName(delivery,player),"%points%",Integer.toString(delivery.contributions.getOrDefault(player.getUniqueId(),0)),"%minutes%",plugin.deliveries().durationText(delivery,player));
        }else{
            progress = total == 0 ? 0 : Math.max(0, Math.min(1, (double) current / total));
            title = plugin.languages().text(player, "bossbar", "%name%", plugin.deliveries().displayName(delivery, player), "%percent%", Integer.toString((int) (progress * 100)), "%minutes%", plugin.deliveries().durationText(delivery,player));
        }
        BossBar bar = bars.computeIfAbsent(player.getUniqueId(), ignored -> {
            BossBar created = Bukkit.createBossBar("", BarColor.YELLOW, BarStyle.SEGMENTED_10); created.addPlayer(player); return created;
        });
        bar.setTitle(ChatColor.translateAlternateColorCodes('&', title));
        bar.setProgress(progress);
        bar.setVisible(true);
    }

    private void remove(Player player) {
        BossBar bar = bars.remove(player.getUniqueId());
        if (bar != null) bar.removeAll();
    }

    public void close() { bars.values().forEach(BossBar::removeAll); bars.clear(); }
}
