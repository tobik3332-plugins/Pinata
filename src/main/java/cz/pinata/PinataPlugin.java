package cz.pinata;

import cz.pinata.command.AdminPinataCommand;
import cz.pinata.command.PinataCommand;
import cz.pinata.config.ConfigManager;
import cz.pinata.discord.DiscordWebhookService;
import cz.pinata.event.EventExecutor;
import cz.pinata.listener.PinataListener;
import cz.pinata.manager.PinataManager;
import cz.pinata.reward.RewardDispatcher;
import cz.pinata.visual.VisualManager;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class PinataPlugin extends JavaPlugin {

    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private ConfigManager configManager;
    private VisualManager visualManager;
    private RewardDispatcher rewardDispatcher;
    private EventExecutor eventExecutor;
    private DiscordWebhookService discordWebhookService;
    private PinataManager pinataManager;
    private boolean nexoPresent;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.nexoPresent = getServer().getPluginManager().getPlugin("Nexo") != null;

        this.configManager = new ConfigManager(this);
        this.visualManager = new VisualManager(this);
        this.rewardDispatcher = new RewardDispatcher(this);
        this.eventExecutor = new EventExecutor(this);
        this.discordWebhookService = new DiscordWebhookService(this);
        this.pinataManager = new PinataManager(this);

        registerCommands();
        getServer().getPluginManager().registerEvents(new PinataListener(this), this);

        this.pinataManager.startLoops();
        getLogger().info("Pinata plugin zapnut. Nexo detekovano: " + nexoPresent);
    }

    @Override
    public void onDisable() {
        if (pinataManager != null) {
            pinataManager.shutdown();
        }
    }

    private void registerCommands() {
        PluginCommand pinataCmd = getCommand("pinata");
        if (pinataCmd != null) {
            PinataCommand executor = new PinataCommand(this);
            pinataCmd.setExecutor(executor);
        }

        PluginCommand adminCmd = getCommand("apinata");
        if (adminCmd != null) {
            AdminPinataCommand executor = new AdminPinataCommand(this);
            adminCmd.setExecutor(executor);
            adminCmd.setTabCompleter(executor);
        }
    }

    public MiniMessage miniMessage() {
        return miniMessage;
    }

    public ConfigManager configManager() {
        return configManager;
    }

    public VisualManager visualManager() {
        return visualManager;
    }

    public RewardDispatcher rewardDispatcher() {
        return rewardDispatcher;
    }

    public EventExecutor eventExecutor() {
        return eventExecutor;
    }

    public DiscordWebhookService discordWebhookService() {
        return discordWebhookService;
    }

    public PinataManager pinataManager() {
        return pinataManager;
    }

    public boolean isNexoPresent() {
        return nexoPresent;
    }
}
