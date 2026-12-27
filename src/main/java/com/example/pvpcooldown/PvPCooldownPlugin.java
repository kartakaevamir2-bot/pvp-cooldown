package com.example.pvpcooldown;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PvPCooldownPlugin extends JavaPlugin implements Listener {

    private final Map<UUID, Long> pvpUntil = new HashMap<>();
    private final Map<UUID, Long> pearlCooldown = new HashMap<>();
    private final Map<UUID, Long> gappleCooldown = new HashMap<>();

    private long pvpDurationMs;
    private long pearlCooldownMs;
    private long gappleCooldownMs;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        pvpDurationMs = getConfig().getLong("pvp-duration-seconds", 15) * 1000L;
        pearlCooldownMs = getConfig().getLong("ender-pearl-cooldown-seconds", 15) * 1000L;
        gappleCooldownMs = getConfig().getLong("golden-apple-cooldown-seconds", 10) * 1000L;

        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("PvPCooldown для Paper 26.3 включён!");
    }

    private boolean isInPvP(Player player) {
        Long until = pvpUntil.get(player.getUniqueId());
        return until != null && System.currentTimeMillis() < until;
    }

    private void tagPvP(Player player) {
        pvpUntil.put(player.getUniqueId(), System.currentTimeMillis() + pvpDurationMs);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDamage(EntityDamageByEntityEvent event) {
        if (event.getEntity() instanceof Player victim) {
            Player attacker = null;
            if (event.getDamager() instanceof Player p) {
                attacker = p;
            } else if (event.getDamager() instanceof Projectile proj
                    && proj.getShooter() instanceof Player p) {
                attacker = p;
            }

            if (attacker != null && !attacker.getUniqueId().equals(victim.getUniqueId())) {
                tagPvP(victim);
                tagPvP(attacker);
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPearlThrow(ProjectileLaunchEvent event) {
        if (!(event.getEntity() instanceof EnderPearl)) return;
        if (!(event.getEntity().getShooter() instanceof Player player)) return;

        if (!isInPvP(player)) return;

        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long until = pearlCooldown.get(id);

        if (until != null && now < until) {
            long leftSec = (until - now + 999) / 1000;
            player.sendMessage(ChatColor.RED + "Жемчуг Энда на перезарядке! Осталось: " + leftSec + " сек.");
            event.setCancelled(true);
            return;
        }

        pearlCooldown.put(id, now + pearlCooldownMs);
        player.setCooldown(Material.ENDER_PEARL, (int) (pearlCooldownMs / 50));
    }

    @EventHandler(ignoreCancelled = true)
    public void onEatGoldenApple(PlayerItemConsumeEvent event) {
        if (event.getItem().getType() != Material.GOLDEN_APPLE) return;

        Player player = event.getPlayer();
        if (!isInPvP(player)) return;

        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long until = gappleCooldown.get(id);

        if (until != null && now < until) {
            long leftSec = (until - now + 999) / 1000;
            player.sendMessage(ChatColor.RED + "Золотое яблоко на перезарядке! Осталось: " + leftSec + " сек.");
            event.setCancelled(true);
            return;
        }

        gappleCooldown.put(id, now + gappleCooldownMs);
        player.setCooldown(Material.GOLDEN_APPLE, (int) (gappleCooldownMs / 50));
    }
}
