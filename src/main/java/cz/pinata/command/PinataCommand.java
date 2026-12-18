package cz.pinata.command;

import cz.pinata.PinataPlugin;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

public final class PinataCommand implements CommandExecutor {

    private final PinataPlugin plugin;

    public PinataCommand(PinataPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("pinata.pinatacmd")) {
            sender.sendMessage(plugin.configManager().mm("<prefix><red>Nemas opravneni.</red>"));
            return true;
        }

        var mgr = plugin.pinataManager();
        var cfg = plugin.configManager();

        if (mgr.isActive()) {
            double hp = mgr.getActiveEntity().getHealth();
            sender.sendMessage(cfg.mm(
                    cfg.cfg().getString("messages.status-active", "")
                            .replace("<hp>", String.format("%.1f", hp))
                            .replace("<max_hp>", String.format("%.1f", cfg.getMaxHealth()))
            ));
        } else {
            sender.sendMessage(cfg.mm(
                    cfg.cfg().getString("messages.status-timer", "")
                            .replace("<time>", mgr.formatTime(mgr.getSecondsUntilSpawn()))
            ));
        }

        String timeMsg = mgr.isTimeConditionMet()
                ? cfg.cfg().getString("messages.cond-time-ok", "")
                : cfg.cfg().getString("messages.cond-time-fail", "").replace("<mode>", cfg.getTimeMode());
        sender.sendMessage(cfg.mm(timeMsg));

        int online = Bukkit.getOnlinePlayers().size();
        int min = cfg.getMinOnlinePlayers();
        String playersMsg = mgr.isPlayersConditionMet()
                ? cfg.cfg().getString("messages.cond-players-ok", "").replace("<online>", String.valueOf(online)).replace("<min>", String.valueOf(min))
                : cfg.cfg().getString("messages.cond-players-fail", "").replace("<online>", String.valueOf(online)).replace("<min>", String.valueOf(min));
        sender.sendMessage(cfg.mm(playersMsg));
        return true;
    }
}
