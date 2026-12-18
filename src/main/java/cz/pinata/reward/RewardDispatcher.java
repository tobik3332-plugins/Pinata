package cz.pinata.reward;

import cz.pinata.PinataPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;

public final class RewardDispatcher {

    private final PinataPlugin plugin;

    public RewardDispatcher(PinataPlugin plugin) {
        this.plugin = plugin;
    }

    public void dispatchCommands(List<String> commands, Player target) {
        if (commands == null || commands.isEmpty() || target == null) return;
        for (String cmd : commands) {
            String parsed = cmd.replace("<player>", target.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
        }
    }

    public void dispatchCommandsByName(List<String> commands, String playerName) {
        if (commands == null || commands.isEmpty() || playerName == null) return;
        for (String cmd : commands) {
            String parsed = cmd.replace("<player>", playerName);
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
        }
    }
}
