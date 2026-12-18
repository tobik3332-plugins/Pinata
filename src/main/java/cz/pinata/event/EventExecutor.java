package cz.pinata.event;

import cz.pinata.PinataPlugin;
import cz.pinata.config.ConfigManager.PinataEventConfig;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;

public final class EventExecutor {

    private final PinataPlugin plugin;

    public EventExecutor(PinataPlugin plugin) {
        this.plugin = plugin;
    }

    public void execute(PinataEventConfig event, LivingEntity pinata, Runnable onHideStart, Runnable onHideEnd) {
        if (pinata == null || !pinata.isValid()) return;

        switch (event.type()) {
            case "KNOCKBACK" -> {
                Vector jump = pinata.getVelocity().setY(0.55);
                pinata.setVelocity(jump);

                plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    if (!pinata.isValid()) return;
                    Location center = pinata.getLocation();
                    center.getWorld().spawnParticle(
                            event.waveParticle(),
                            center,
                            event.waveCount(),
                            event.radius() * 0.4,
                            0.2,
                            event.radius() * 0.4,
                            0.05
                    );
                    for (Entity nearby : center.getWorld().getNearbyEntities(center, event.radius(), event.radius(), event.radius())) {
                        if (nearby instanceof Player player) {
                            Vector dir = player.getLocation().toVector().subtract(center.toVector()).normalize();
                            dir.setY(0.45).multiply(event.knockbackStrength());
                            player.setVelocity(dir);
                        }
                    }
                }, 14L);
            }
            case "EFFECT" -> {
                if (event.effectType() == null) return;
                Location center = pinata.getLocation();
                for (Entity nearby : center.getWorld().getNearbyEntities(center, event.radius(), event.radius(), event.radius())) {
                    if (nearby instanceof Player player) {
                        player.addPotionEffect(new PotionEffect(event.effectType(), event.durationTicks(), event.amplifier()));
                    }
                }
            }
            case "INVISIBILITY" -> {
                pinata.setInvisible(true);
                if (onHideStart != null) onHideStart.run();
                plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                    if (pinata.isValid()) {
                        pinata.setInvisible(false);
                    }
                    if (onHideEnd != null) onHideEnd.run();
                }, event.durationSeconds() * 20L);
            }
            default -> {
            }
        }
    }
}
