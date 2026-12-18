package cz.pinata.visual;

import cz.pinata.PinataPlugin;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public final class VisualManager {

    private final PinataPlugin plugin;
    private BossBar bossBar;
    private ArmorStand hologram;

    public VisualManager(PinataPlugin plugin) {
        this.plugin = plugin;
    }

    public void showBossBar(double hp, double maxHp) {
        hideBossBar();
        String raw = plugin.configManager().cfg().getString("bossbar.active-title", "<gold>PIÑATA</gold>");
        Component title = plugin.configManager().mm(
                raw.replace("<hp>", String.format("%.1f", hp))
                   .replace("<max_hp>", String.format("%.1f", maxHp))
        );
        float progress = (float) Math.max(0.0, Math.min(1.0, hp / maxHp));
        this.bossBar = BossBar.bossBar(
                title,
                progress,
                plugin.configManager().getBossBarColor(),
                plugin.configManager().getBossBarOverlay()
        );
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showBossBar(bossBar);
        }
    }

    public void updateBossBar(double hp, double maxHp, String top1Name) {
        if (bossBar == null) return;
        String raw = plugin.configManager().cfg().getString("bossbar.active-title", "<gold>PIÑATA</gold>");
        Component title = plugin.configManager().mm(
                raw.replace("<hp>", String.format("%.1f", hp))
                   .replace("<max_hp>", String.format("%.1f", maxHp))
                   .replace("<top1>", top1Name == null ? "-" : top1Name)
        );
        bossBar.name(title);
        bossBar.progress((float) Math.max(0.0, Math.min(1.0, hp / maxHp)));
    }

    public void showDefeatedBossBar(String top1Name) {
        if (bossBar == null) return;
        String raw = plugin.configManager().cfg().getString("bossbar.defeated-title", "<green>PORAŽENA</green>");
        bossBar.name(plugin.configManager().mm(raw.replace("<top1>", top1Name == null ? "-" : top1Name)));
        bossBar.progress(0f);
    }

    public void hideBossBar() {
        if (bossBar == null) return;
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.hideBossBar(bossBar);
        }
        bossBar = null;
    }

    public void spawnOrUpdateHologram(LivingEntity entity, double hp, double maxHp, boolean hidden) {
        if (!plugin.configManager().isHologramEnabled() || entity == null || !entity.isValid()) {
            removeHologram();
            return;
        }
        Vector offset = plugin.configManager().getHologramOffset();
        Location loc = entity.getLocation().clone().add(offset);

        if (hologram == null || !hologram.isValid()) {
            removeHologram();
            hologram = (ArmorStand) loc.getWorld().spawnEntity(loc, EntityType.ARMOR_STAND);
            hologram.setInvisible(true);
            hologram.setMarker(true);
            hologram.setGravity(false);
            hologram.setInvulnerable(true);
            hologram.setSilent(true);
            hologram.setCustomNameVisible(true);
        } else {
            hologram.teleport(loc);
        }

        hologram.setCustomNameVisible(!hidden);
        if (!hidden) {
            String raw = plugin.configManager().cfg().getString("hologram.text", "PIÑATA");
            Component comp = plugin.configManager().mm(
                    raw.replace("<hp>", String.format("%.1f", hp))
                       .replace("<max_hp>", String.format("%.1f", maxHp))
            );
            hologram.customName(comp);
        }
    }

    public void removeHologram() {
        if (hologram != null) {
            hologram.remove();
            hologram = null;
        }
    }
}
