package zvezdo4et.playertracker;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import zvezdo4et.playertracker.commands.CommandManager;
import zvezdo4et.playertracker.hooks.EconomyHook;
import zvezdo4et.playertracker.hooks.TrackerExpansion;
import zvezdo4et.playertracker.listeners.PlayerActionListener;
import zvezdo4et.playertracker.listeners.StatsListener;
import zvezdo4et.playertracker.storage.Database;
import zvezdo4et.playertracker.storage.LogManager;
import zvezdo4et.playertracker.storage.StatsManager;

import java.io.File;
import java.util.Objects;

public final class PlayerTracker extends JavaPlugin {
    private static PlayerTracker instance;
    private FileConfiguration messagesConfig;
    private LogManager logManager;
    private CommandManager commandManager;
    private Database database;
    private StatsManager statsManager;

    @Override
    public void onEnable() {
        instance = this;
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }

        saveDefaultConfig();
        getConfig().options().copyDefaults(true);
        saveResource("message.yml", false);
        saveResource("message_en.yml", false);
        if (getResource("placeholders.txt") != null) {
            saveResource("placeholders.txt", false);
        }
        reloadMessages();

        database = new Database(getDataFolder(), getConfig().getConfigurationSection("database"));
        database.connect();

        statsManager = new StatsManager(this, database);
        statsManager.loadConfigData(getConfig());

        if (!EconomyHook.setupEconomy()) {
            getLogger().severe(String.format("[%s] - Vault или плагин на экономику не найдены! Баланс будет 0.", getDescription().getName()));
        }

        File logsDir = new File(getDataFolder(), "logs");
        if (!logsDir.exists()) {
            logsDir.mkdirs();
        }

        // Менеджеры
        this.logManager = new LogManager(this);
        this.commandManager = new CommandManager(this);

        // Слушатели
        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new PlayerActionListener(this), this);
        pm.registerEvents(new StatsListener(this), this);
        // Команды
        Objects.requireNonNull(getCommand("tracker")).setExecutor(commandManager);
        Objects.requireNonNull(getCommand("invhist")).setExecutor(commandManager);

        // Плейсхолдеры
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new TrackerExpansion(this).register();
            getLogger().info("PlaceholderAPI expansion registered!");
        }

        String loggerMsg = instance.getMessages().getString("console-start-msg", "The plugin has been launched successfully!");

        getServer().getScheduler().runTaskTimerAsynchronously(this, () -> {
            if (statsManager != null) {
                statsManager.saveAll(false);
            }
        }, 12000L, 12000L); // 12000 тиков = 10 минут

        getLogger().info(loggerMsg);


    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
        if (statsManager != null) {
            statsManager.saveAll(true);
        }
        if (database != null) {
            database.close();
        }
    }

    public static PlayerTracker getInstance() {
        return instance;
    }

    public LogManager getLogManager() {
        return logManager;
    }


    public CommandManager getCommandManager() { return commandManager; }

    public void reloadMessages() {
        String lang = getConfig().getString("language", "ru");
        String fileName = "en".equalsIgnoreCase(lang) ? "message_en.yml" : "message.yml";
        File file = new File(getDataFolder(), fileName);

        if (!file.exists()) {
            saveResource(fileName, false);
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

        if (statsManager != null) {
            statsManager.loadConfigData(getConfig());
        }
        // Перезагружаем message.yml
        reloadMessages();

        String loggerMsg = instance.getMessages().getString("console-reloaded-msg", "Successfully reloaded!");
        getLogger().info(loggerMsg);
    }

    public StatsManager getStatsManager() {
        return statsManager;
    }

}
