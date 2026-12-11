package zvezdo4et.playertracker.storage;

import org.bukkit.configuration.ConfigurationSection;
import zvezdo4et.playertracker.PlayerTracker;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.io.File;

public class Database {
    private Connection connection;
    private final File dataFolder;
    private final ConfigurationSection config;

    public Database(File dataFolder, ConfigurationSection config) {
        this.dataFolder = dataFolder;
        this.config = config;
    }

    public void connect() {
        try {
            if (connection != null && !connection.isClosed()) return;

            String type = config.getString("storage-type", "sqlite").toLowerCase();
            String url;

            switch (type) {
                case "mysql":
                case "mariadb":
                    url = "jdbc:" + type + "://" + config.getString("hostname") + "/" +
                            config.getString("database") + config.getString("connection-parameters");
                    connection = DriverManager.getConnection(url, config.getString("user"), config.getString("password"));
                    break;

                case "postgresql":
                    url = "jdbc:postgresql://" + config.getString("hostname") + "/" + config.getString("database");
                    connection = DriverManager.getConnection(url, config.getString("user"), config.getString("password"));
                    break;

                default:
                    Class.forName("org.sqlite.JDBC");
                    File dbFile = new File(dataFolder, "database.db");
                    url = "jdbc:sqlite:" + dbFile.getAbsolutePath();
                    connection = DriverManager.getConnection(url);
                    break;
            }

            setupTables();
        } catch (Exception e) {
            PlayerTracker.getInstance().getLogger().severe("Failed to connect to database: " + e.getMessage());
        }
    }

    private void setupTables() {
        try (Statement s = connection.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS player_stats (" +
                    "name VARCHAR(32) PRIMARY KEY, " +
                    "playersKilled INTEGER DEFAULT 0, " +
                    "deaths INTEGER DEFAULT 0, " +
                    "firstJoin BIGINT, " +
                    "lastJoin BIGINT, " +
                    "timePlayed BIGINT DEFAULT 0)");

            s.execute("CREATE TABLE IF NOT EXISTS player_details (" +
                    "name VARCHAR(32), " +
                    "type VARCHAR(16), " +
                    "key_name VARCHAR(64), " +
                    "amount INTEGER, " +
                    "PRIMARY KEY (name, type, key_name))");

            s.execute("CREATE TABLE IF NOT EXISTS player_broken_items (" +
                    "name VARCHAR(32), " +
                    "item_type VARCHAR(64), " +
                    "enchantments TEXT, " +
                    "amount INTEGER DEFAULT 1, " +
                    "PRIMARY KEY (name, item_type, enchantments))");
            s.execute("CREATE TABLE IF NOT EXISTS player_potion_use (" +
                    "name VARCHAR(32), " +
                    "item_type VARCHAR(64), " +
                    "effects TEXT, " +
                    "amount INTEGER DEFAULT 1, " +
                    "PRIMARY KEY (name, item_type, effects))");
        } catch (SQLException e) {
            PlayerTracker.getInstance().getLogger().severe("Failed to create database tables: " + e.getMessage());
        }
    }

    public void close() {
        try { if (connection != null) connection.close(); } catch (SQLException e) { PlayerTracker.getInstance().getLogger().warning("Failed to close database connection: " + e.getMessage()); }
    }

    public Connection getConnection() { return connection; }
}