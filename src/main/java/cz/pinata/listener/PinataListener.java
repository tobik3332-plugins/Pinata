package cz.pinata.listener;

import cz.pinata.PinataPlugin;
import cz.pinata.manager.PinataManager;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;

public final class PinataListener implements Listener {

    private final PinataPlugin plugin;

    public PinataListener(PinataPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        Entity victim = event.getEntity();
        if (!victim.hasMetadata(PinataManager.META_KEY)) return;

        if (event.getDamager() instanceof Player player && victim instanceof LivingEntity living) {
            double finalDamage = event.getFinalDamage();
            plugin.pinataManager().onPinataHit(player, finalDamage);

            if (living.getHealth() - finalDamage <= 0.0) {
                event.setCancelled(true);
                plugin.pinataManager().killPinata(true);
            }
        }
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        if (event.getEntity().hasMetadata(PinataManager.META_KEY)) {
            event.getDrops().clear();
            event.setDroppedExp(0);
            plugin.pinataManager().killPinata(true);
        }
    }
}
