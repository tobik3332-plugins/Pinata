package cz.pinata.config;

import cz.pinata.PinataPlugin;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ConfigManager {

    public record PinataEventConfig(
            double hpThreshold,
            String type,
            double knockbackStrength,
            double radius,
            Particle waveParticle,
            int waveCount,
            PotionEffectType effectType,
            int durationTicks,
            int amplifier,
            int durationSeconds
    ) {}

    private final PinataPlugin plugin;

    public ConfigManager(PinataPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        plugin.reloadConfig();
    }

    public FileConfiguration cfg() {
        return plugin.getConfig();
    }

    public Component mm(String raw) {
        String prefix = cfg().getString("messages.prefix", "");
        String replaced = raw.replace("<prefix>", prefix);
        return plugin.miniMessage().deserialize(replaced);
    }

    public Location getSpawnLocation() {
        String worldName = cfg().getString("spawn.world", "world");
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            world = Bukkit.getWorlds().getFirst();
        }
        return new Location(
                world,
                cfg().getDouble("spawn.x", 0.0),
                cfg().getDouble("spawn.y", 65.0),
                cfg().getDouble("spawn.z", 0.0),
                (float) cfg().getDouble("spawn.yaw", 0.0),
                (float) cfg().getDouble("spawn.pitch", 0.0)
        );
    }

    public void setSpawnLocation(Location loc) {
        cfg().set("spawn.world", loc.getWorld().getName());
        cfg().set("spawn.x", loc.getX());
        cfg().set("spawn.y", loc.getY());
        cfg().set("spawn.z", loc.getZ());
        cfg().set("spawn.yaw", loc.getYaw());
        cfg().set("spawn.pitch", loc.getPitch());
        plugin.saveConfig();
    }

    public int getIntervalSeconds() {
        return Math.max(10, cfg().getInt("spawn.interval-seconds", 1800));
    }

    public int getAnnounceIntervalSeconds() {
        return Math.max(10, cfg().getInt("spawn.announce-interval-seconds", 300));
    }

    public Sound getSpawnSound() {
        String name = cfg().getString("spawn.sound", "ENTITY_PLAYER_LEVELUP");
        try {
            return Sound.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return Sound.ENTITY_PLAYER_LEVELUP;
        }
    }

    public String getTimeMode() {
        return cfg().getString("conditions.time-mode", "ANY").toUpperCase();
    }

    public int getMinOnlinePlayers() {
        return Math.max(0, cfg().getInt("conditions.min-online-players", 1));
    }

    public EntityType getEntityType() {
        String name = cfg().getString("entity.type", "LLAMA");
        try {
            return EntityType.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return EntityType.LLAMA;
        }
    }

    public double getMaxHealth() {
        return Math.max(1.0, cfg().getDouble("entity.max-health", 200.0));
    }

    public boolean dealsDamage() {
        return cfg().getBoolean("entity.deals-damage", false);
    }

    public int getFleeDurationSeconds() {
        return Math.max(1, cfg().getInt("entity.flee-duration-seconds", 8));
    }

    public boolean isMoveParticlesEnabled() {
        return cfg().getBoolean("entity.move-particles.enabled", true);
    }

    public Particle getMoveParticle() {
        String name = cfg().getString("entity.move-particles.particle", "HAPPY_VILLAGER");
        try {
            return Particle.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return Particle.HAPPY_VILLAGER;
        }
    }

    public int getMoveParticleCount() {
        return Math.max(1, cfg().getInt("entity.move-particles.count", 3));
    }

    public double getMoveParticleOffset() {
        return cfg().getDouble("entity.move-particles.offset", 0.35);
    }

    public boolean isHologramEnabled() {
        return cfg().getBoolean("hologram.enabled", true);
    }

    public Vector getHologramOffset() {
        return new Vector(
                cfg().getDouble("hologram.offset.x", 0.0),
                cfg().getDouble("hologram.offset.y", 2.4),
                cfg().getDouble("hologram.offset.z", 0.0)
        );
    }

    public BossBar.Color getBossBarColor() {
        try {
            return BossBar.Color.valueOf(cfg().getString("bossbar.color", "PINK").toUpperCase());
        } catch (IllegalArgumentException ex) {
            return BossBar.Color.PINK;
        }
    }

    public BossBar.Overlay getBossBarOverlay() {
        try {
            return BossBar.Overlay.valueOf(cfg().getString("bossbar.overlay", "SEGMENTED_10").toUpperCase());
        } catch (IllegalArgumentException ex) {
            return BossBar.Overlay.SEGMENTED_10;
        }
    }

    public List<PinataEventConfig> getEvents() {
        List> rawList = cfg().getMapList("events");
        if (rawList.isEmpty()) return Collections.emptyList();
        List<PinataEventConfig> result = new ArrayList<>();
        for (Map<?, ?> map : rawList) {
            double threshold = toDouble(map.get("hp-threshold"), 100.0);
            String type = String.valueOf(map.getOrDefault("type", "KNOCKBACK")).toUpperCase();
            double kb = toDouble(map.get("knockback-strength"), 1.2);
            double radius = toDouble(map.get("radius"), 6.0);
            Particle waveParticle = parseParticle(String.valueOf(map.getOrDefault("wave-particle", "CLOUD")));
            int waveCount = (int) toDouble(map.get("wave-count"), 40);
            PotionEffectType effectType = PotionEffectType.getByName(String.valueOf(map.getOrDefault("effect", "SLOWNESS")).toUpperCase());
            int durationTicks = (int) toDouble(map.get("duration-ticks"), 100);
            int amplifier = (int) toDouble(map.get("amplifier"), 1);
            int durationSeconds = (int) toDouble(map.get("duration-seconds"), 5);

            result.add(new PinataEventConfig(
                    threshold, type, kb, radius, waveParticle, waveCount,
                    effectType, durationTicks, amplifier, durationSeconds
            ));
        }
        return result;
    }

    public double getHitRewardChance() {
        return cfg().getDouble("rewards.hit-chance", 0.25);
    }

    public List<String> getHitRewardCommands() {
        return cfg().getStringList("rewards.hit-commands");
    }

    public List<String> getTopDamageCommands() {
        return cfg().getStringList("rewards.top-damage-commands");
    }

    public Map<Integer, List<String>> getLeaderboardCommands() {
        Map<Integer, List<String>> map = new HashMap<>();
        ConfigurationSection section = cfg().getConfigurationSection("rewards.leaderboard-commands");
        if (section == null) return map;
        for (String key : section.getKeys(false)) {
            try {
                int pos = Integer.parseInt(key);
                map.put(pos, section.getStringList(key));
            } catch (NumberFormatException ignored) {
            }
        }
        return map;
    }

    private Particle parseParticle(String name) {
        try {
            return Particle.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return Particle.CLOUD;
        }
    }

    private double toDouble(Object o, double def) {
        if (o instanceof Number n) return n.doubleValue();
        try {
            return Double.parseDouble(String.valueOf(o));
        } catch (Exception e) {
            return def;
        }
    }
}
