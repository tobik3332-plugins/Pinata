package cz.pinata.command;

import cz.pinata.PinataPlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class AdminPinataCommand implements CommandExecutor, TabCompleter {

    private final PinataPlugin plugin;

    public AdminPinataCommand(PinataPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sender.sendMessage(plugin.configManager().mm("<prefix><yellow>Pouziti: /apinata <reload|setspawn|spawn|kill></yellow>"));
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "reload" -> {
                if (!sender.hasPermission("pinata.reload")) {
                    sender.sendMessage(plugin.configManager().mm("<prefix><red>Nemas opravneni pinata.reload.</red>"));
                    return true;
                }
                plugin.configManager().reload();
                sender.sendMessage(plugin.configManager().mm("<prefix><green>Konfigurace reloadnuta.</green>"));
            }
            case "setspawn" -> {
                if (!sender.hasPermission("pinata.admin")) {
                    sender.sendMessage(plugin.configManager().mm("<prefix><red>Nemas opravneni pinata.admin.</red>"));
                    return true;
                }
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("Tento prikaz muze pouzit pouze hrac.");
                    return true;
                }
                plugin.configManager().setSpawnLocation(player.getLocation());
                plugin.pinataManager().forceSpawn();
                sender.sendMessage(plugin.configManager().mm("<prefix><green>Spawn nastaven a pinata aktualizovana podle config.yml.</green>"));
            }
            case "spawn" -> {
                if (!sender.hasPermission("pinata.admin")) {
                    sender.sendMessage(plugin.configManager().mm("<prefix><red>Nemas opravneni pinata.admin.</red>"));
                    return true;
                }
                plugin.pinataManager().forceSpawn();
                sender.sendMessage(plugin.configManager().mm("<prefix><green>Timer resetovan a pinata spawnuta.</green>"));
            }
            case "kill" -> {
                if (!sender.hasPermission("pinata.admin")) {
                    sender.sendMessage(plugin.configManager().mm("<prefix><red>Nemas opravneni pinata.admin.</red>"));
                    return true;
                }
                plugin.pinataManager().killPinata(false);
                sender.sendMessage(plugin.configManager().mm("<prefix><yellow>Pinata ukoncena a timer resetovan.</yellow>"));
            }
            default -> sender.sendMessage(plugin.configManager().mm("<prefix><yellow>Pouziti: /apinata <reload|setspawn|spawn|kill></yellow>"));
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            return List.of("reload", "setspawn", "spawn", "kill");
        }
        return List.of();
    }
}
