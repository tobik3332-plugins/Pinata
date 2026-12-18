package cz.pinata.manager;

import cz.pinata.PinataPlugin;
import cz.pinata.combat.CombatTracker;
import cz.pinata.config.ConfigManager.PinataEventConfig;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class PinataManager {

    public static final String META_KEY = "pinata_entity";

    private final PinataPlugin plugin;
    private final CombatTracker combatTracker = new CombatTracker();

    private LivingEntity activeEntity;
    private int secondsUntilSpawn;
    private int secondsSinceSpawn;
    private boolean hologramHidden;
    private long lastHitMillis;
    private ScheduledTask mainTask;

    public PinataManager(PinataPlugin plugin) {
        this.plugin = plugin;
        resetTimer();
    }

    public void startLoops() {
        stopLoops();
        mainTask = plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(plugin, task -> tick(), 20L, 20L);
    }

    public void stopLoops() {
        if (mainTask != null) {
            mainTask.cancel();
            mainTask = null;
        }
    }

    public void shutdown() {
        stopLoops();
        removeEntityOnly();
        plugin.visualManager().removeHologram();
        plugin.visualManager().hideBossBar();
    }

    public void resetTimer() {
        this.secondsUntilSpawn = plugin.configManager().getIntervalSeconds();
        this.secondsSinceSpawn = 0;
    }

    public int getSecondsUntilSpawn() {
        return secondsUntilSpawn;
    }

    public boolean isActive() {
        return activeEntity != null && activeEntity.isValid() && !activeEntity.isDead();
    }

    public LivingEntity getActiveEntity() {
        return activeEntity;
    }

    public boolean isTimeConditionMet() {
        String mode = plugin.configManager().getTimeMode();
        long time = plugin.configManager().getSpawnLocation().getWorld().getTime();
        boolean isDay = time < 12300 || time > 23850;
        return switch (mode) {
            case "DAY" -> isDay;
            case "NIGHT" -> !isDay;
            default -> true;
        };
    }

    public boolean isPlayersConditionMet() {
        return Bukkit.getOnlinePlayers().size() >= plugin.configManager().getMinOnlinePlayers();
    }

    public void forceSpawn() {
        killPinata(false);
        resetTimer();
        spawnPinata();
    }

    public void killPinata(boolean byCombat) {
        if (!isActive()) {
            resetTimer();
            return;
        }

        List<CombatTracker.PlayerStats> top3 = combatTracker.topPlayers(3);
        CombatTracker.PlayerStats top1 = combatTracker.topDamagePlayer();

        removeEntityOnly();
        plugin.visualManager().removeHologram();
        plugin.visualManager().showDefeatedBossBar(top1 != null ? top1.name() : "-");

        String endMsg = plugin.configManager().cfg().getString("messages.defeated", "<gold>Piňata poražena!</gold>");
        Bukkit.broadcast(plugin.configManager().mm(endMsg));

        if (!top3.isEmpty()) {
            Bukkit.broadcast(plugin.configManager().mm(plugin.configManager().cfg().getString("messages.leaderboard-header", "")));
            String lineTemplate = plugin.configManager().cfg().getString("messages.leaderboard-line", "");
            Map<Integer, List<String>> lbCmds = plugin.configManager().getLeaderboardCommands();

            for (int i = 0; i < top3.size(); i++) {
                int pos = i + 1;
                CombatTracker.PlayerStats st = top3.get(i);
                Bukkit.broadcast(plugin.configManager().mm(
                        lineTemplate.replace("<pos>", String.valueOf(pos))
                                    .replace("<player>", st.name())
                                    .replace("<damage>", String.format("%.1f", st.damage()))
                                    .replace("<hits>", String.valueOf(st.hits()))
                ));
                plugin.rewardDispatcher().dispatchCommandsByName(lbCmds.get(pos), st.name());
            }
        }

        if (top1 != null) {
            plugin.rewardDispatcher().dispatchCommandsByName(plugin.configManager().getTopDamageCommands(), top1.name());
        }

        String dcEnd = plugin.configManager().cfg().getString("discord.end-message", "")
                .replace("<top1>", top1 != null ? top1.name() : "-");
        plugin.discordWebhookService().sendMessage(dcEnd);

        plugin.getServer().getGlobalRegionScheduler().runDelayed(plugin, t -> plugin.visualManager().hideBossBar(),
                plugin.configManager().cfg().getInt("bossbar.defeated-seconds", 10) * 20L);

        resetTimer();
    }

    public void spawnPinata() {
        removeEntityOnly();
        combatTracker.reset();
        hologramHidden = false;

        Location loc = plugin.configManager().getSpawnLocation();
        Entity entity = loc.getWorld().spawnEntity(loc, plugin.configManager().getEntityType());
        if (!(entity instanceof LivingEntity living)) {
            entity.remove();
            return;
        }

        double maxHp = plugin.configManager().getMaxHealth();
        var maxAttr = living.getAttribute(Attribute.MAX_HEALTH);
        if (maxAttr != null) {
            maxAttr.setBaseValue(maxHp);
        }
        living.setHealth(maxHp);
        living.setMetadata(META_KEY, new FixedMetadataValue(plugin, true));
        living.setRemoveWhenFarAway(false);

        this.activeEntity = living;
        this.secondsSinceSpawn = 0;

        plugin.visualManager().showBossBar(maxHp, maxHp);
        plugin.visualManager().spawnOrUpdateHologram(living, maxHp, maxHp, false);

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(
                    player.getLocation(),
                    plugin.configManager().getSpawnSound(),
                    (float) plugin.configManager().cfg().getDouble("spawn.sound-volume", 1.0),
                    (float) plugin.configManager().cfg().getDouble("spawn.sound-pitch", 1.2)
            );
        }

        Bukkit.broadcast(plugin.configManager().mm(plugin.configManager().cfg().getString("messages.spawned", "")));
        plugin.discordWebhookService().sendMessage(plugin.configManager().cfg().getString("discord.start-message", ""));
    }

    public void onPinataHit(Player attacker, double finalDamage) {
        if (!isActive()) return;

        UUID uuid = attacker.getUniqueId();
        combatTracker.recordHit(uuid, attacker.getName(), finalDamage);
        lastHitMillis = System.currentTimeMillis();

        if (activeEntity instanceof Mob mob) {
            mob.getPathfinder().moveTo(
                    mob.getLocation().clone().add(
                            (Math.random() - 0.5) * 14,
                            0,
                            (Math.random() - 0.5) * 14
                    )
            );
        }

        if (Math.random() < plugin.configManager().getHitRewardChance()) {
            plugin.rewardDispatcher().dispatchCommands(plugin.configManager().getHitRewardCommands(), attacker);
        }

        double remainingHp = Math.max(0.0, activeEntity.getHealth() - finalDamage);
        List<PinataEventConfig> events = plugin.configManager().getEvents();
        for (int i = 0; i < events.size(); i++) {
            PinataEventConfig ev = events.get(i);
            if (remainingHp <= ev.hpThreshold() && combatTracker.markEventTriggered(i)) {
                plugin.eventExecutor().execute(
                        ev,
                        activeEntity,
                        () -> hologramHidden = true,
                        () -> hologramHidden = false
                );
            }
        }
    }

    private void tick() {
        if (isActive()) {
            secondsSinceSpawn++;
            double hp = activeEntity.getHealth();
            double maxHp = plugin.configManager().getMaxHealth();

            CombatTracker.PlayerStats top1 = combatTracker.topDamagePlayer();
            plugin.visualManager().updateBossBar(hp, maxHp, top1 != null ? top1.name() : "-");
            plugin.visualManager().spawnOrUpdateHologram(activeEntity, hp, maxHp, hologramHidden);

            if (plugin.configManager().isMoveParticlesEnabled() && !hologramHidden) {
                activeEntity.getWorld().spawnParticle(
                        plugin.configManager().getMoveParticle(),
                        activeEntity.getLocation().add(0, 0.4, 0),
                        plugin.configManager().getMoveParticleCount(),
                        plugin.configManager().getMoveParticleOffset(),
                        0.15,
                        plugin.configManager().getMoveParticleOffset(),
                        0.01
                );
            }

            long fleeMs = plugin.configManager().getFleeDurationSeconds() * 1000L;
            if (activeEntity instanceof Mob mob && System.currentTimeMillis() - lastHitMillis > fleeMs) {
                mob.getPathfinder().stopPathfinding();
            }

            int announceEvery = plugin.configManager().getAnnounceIntervalSeconds();
            if (secondsSinceSpawn % announceEvery == 0) {
                String msg = plugin.configManager().cfg().getString("messages.status-active", "")
                        .replace("<hp>", String.format("%.1f", hp))
                        .replace("<max_hp>", String.format("%.1f", maxHp));
                Bukkit.broadcast(plugin.configManager().mm(msg));
            }
            return;
        }

        secondsUntilSpawn--;
        int announceEvery = plugin.configManager().getAnnounceIntervalSeconds();
        if (secondsUntilSpawn > 0 && secondsUntilSpawn % announceEvery == 0) {
            String formatted = formatTime(secondsUntilSpawn);
            Bukkit.broadcast(plugin.configManager().mm(
                    plugin.configManager().cfg().getString("messages.status-timer", "").replace("<time>", formatted)
            ));
            plugin.discordWebhookService().sendMessage(
                    plugin.configManager().cfg().getString("discord.countdown-message", "").replace("<time>", formatted)
            );
        }

        if (secondsUntilSpawn <= 0) {
            if (isTimeConditionMet() && isPlayersConditionMet()) {
                spawnPinata();
            } else {
                resetTimer();
            }
        }
    }

    public String formatTime(int totalSeconds) {
        int mins = totalSeconds / 60;
        int secs = totalSeconds % 60;
        return String.format("%02d:%02d", mins, secs);
    }

    private void removeEntityOnly() {
        if (activeEntity != null) {
            activeEntity.remove();
            activeEntity = null;
        }
    }
}
