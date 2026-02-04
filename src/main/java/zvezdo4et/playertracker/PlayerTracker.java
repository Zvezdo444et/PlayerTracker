package zvezdo4et.playertracker;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import zvezdo4et.playertracker.commands.CommandManager;
import zvezdo4et.playertracker.listeners.PlayerActionListener;
import zvezdo4et.playertracker.models.InventorySerializer;
import zvezdo4et.playertracker.storage.LogManager;

import java.io.File;
import java.util.Objects;

public final class PlayerTracker extends JavaPlugin {
    private static PlayerTracker instance;
    private FileConfiguration messagesConfig;
    private LogManager logManager;
    private InventorySerializer inventorySerializer;
    private CommandManager commandManager;

    @Override
    public void onEnable() {
        instance = this;
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }

        saveDefaultConfig();
        getConfig().options().copyDefaults(true);
        saveResource("message.yml", false);
        reloadMessages();

        File logsDir = new File(getDataFolder(), "logs");
        if (!logsDir.exists()) {
            logsDir.mkdirs();
        }

        // storage
        this.logManager = new LogManager(this);
        this.commandManager = new CommandManager(this);

        // Слушатели
        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new PlayerActionListener(this), this);

        // Команды
        Objects.requireNonNull(getCommand("tracker")).setExecutor(commandManager);
        Objects.requireNonNull(getCommand("invhist")).setExecutor(commandManager);



        String loggerMsg = instance.getMessages().getString("console-start-msg", "The plugin has been launched successfully!");
        getLogger().info(loggerMsg);
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
    }

    public static PlayerTracker getInstance() {
        return instance;
    }

    public LogManager getLogManager() {
        return logManager;
    }

    public InventorySerializer getInventorySerializer() {
        return inventorySerializer;
    }

    public CommandManager getCommandManager() { return commandManager; }

    public void reloadMessages() {
        File file = new File(getDataFolder(), "message.yml");

        // Если файла нет в папке плагина, копируем его из JAR
        if (!file.exists()) {
            saveResource("message.yml", false);
        }
        this.messagesConfig = YamlConfiguration.loadConfiguration(file);
    }

    public FileConfiguration getMessages() {
        if (messagesConfig == null) reloadMessages();
        return messagesConfig;
    }

    public void reloadPlugin() {
        // Перезагружаем config.yml
        reloadConfig();

        // Перезагружаем message.yml
        reloadMessages();

        String loggerMsg = instance.getMessages().getString("console-reloaded-msg", "Successfully reloaded!");
        getLogger().info(loggerMsg);
    }

}
