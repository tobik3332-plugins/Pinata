package cz.pinata.combat;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class CombatTracker {

    public record PlayerStats(UUID uuid, String name, double damage, int hits) {}

    private final Map<UUID, String> names = new HashMap<>();
    private final Map<UUID, Double> damageMap = new HashMap<>();
    private final Map<UUID, Integer> hitMap = new HashMap<>();
    private final Set<Integer> triggeredEvents = new HashSet<>();

    public void reset() {
        names.clear();
        damageMap.clear();
        hitMap.clear();
        triggeredEvents.clear();
    }

    public void recordHit(UUID uuid, String name, double damage) {
        names.put(uuid, name);
        damageMap.merge(uuid, damage, Double::sum);
        hitMap.merge(uuid, 1, Integer::sum);
    }

    public boolean markEventTriggered(int index) {
        return triggeredEvents.add(index);
    }

    public List<PlayerStats> topPlayers(int limit) {
        return damageMap.entrySet().stream()
                .sorted(Map.Entry.<UUID, Double>comparingByValue().reversed())
                .limit(limit)
                .map(e -> new PlayerStats(
                        e.getKey(),
                        names.getOrDefault(e.getKey(), "Unknown"),
                        e.getValue(),
                        hitMap.getOrDefault(e.getKey(), 0)
                ))
                .toList();
    }

    public PlayerStats topDamagePlayer() {
        return damageMap.entrySet().stream()
                .max(Comparator.comparingDouble(Map.Entry::getValue))
                .map(e -> new PlayerStats(
                        e.getKey(),
                        names.getOrDefault(e.getKey(), "Unknown"),
                        e.getValue(),
                        hitMap.getOrDefault(e.getKey(), 0)
                ))
                .orElse(null);
    }
}
