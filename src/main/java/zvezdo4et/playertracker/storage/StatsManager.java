package zvezdo4et.playertracker.storage;

import org.bukkit.configuration.file.FileConfiguration;
import zvezdo4et.playertracker.PlayerTracker;
import zvezdo4et.playertracker.models.PlayerStats;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

public class StatsManager {
    private final PlayerTracker plugin;
    private final Database database;
    private final Map<String, PlayerStats> activeStats = new HashMap<>();

    public StatsManager(PlayerTracker plugin, Database database) {
        this.plugin = plugin;
        this.database = database;
    }

    public void loadPlayer(String name) {
        name = name.toLowerCase();
        PlayerStats stats = new PlayerStats(name);

        try (PreparedStatement ps = database.getConnection().prepareStatement(
                "SELECT * FROM player_stats WHERE name = ?")) {
            ps.setString(1, name);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                stats.setPlayersKilled(rs.getInt("playersKilled"));
                stats.setDeaths(rs.getInt("deaths"));
                stats.setFirstJoin(rs.getLong("firstJoin"));
                stats.setLastJoin(rs.getLong("lastJoin"));
                stats.setTimePlayed(rs.getLong("timePlayed"));
                loadPlayerDetails(name, stats);
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to load stats for " + name + ": " + e.getMessage());
        }
        activeStats.put(name, stats);
    }

    private void loadPlayerDetails(String name, PlayerStats stats) throws SQLException {
        try (PreparedStatement ps = database.getConnection().prepareStatement(
                "SELECT type, key_name, amount FROM player_details WHERE name = ?")) {
            ps.setString(1, name);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                stats.setDbTotalStat(rs.getString("type"), rs.getString("key_name"), rs.getInt("amount"));
            }
        }

        try (PreparedStatement ps = database.getConnection().prepareStatement(
                "SELECT item_type, enchantments, amount FROM player_broken_items WHERE name = ?")) {
            ps.setString(1, name);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String key = rs.getString("item_type") + "@" + rs.getString("enchantments");
                stats.setDbTotalStat("broken_items", key, rs.getInt("amount"));
            }
        }

        try (PreparedStatement ps = database.getConnection().prepareStatement(
                "SELECT item_type, effects, amount FROM player_potion_use WHERE name = ?")) {
            ps.setString(1, name);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String key = rs.getString("item_type") + "@" + rs.getString("effects");
                stats.setDbTotalStat("potions", key, rs.getInt("amount"));
            }
        }
    }

    public void savePlayer(String name, boolean removeFromMemory) {
        PlayerStats stats = activeStats.get(name.toLowerCase());
        if (stats == null) return;
        stats.updateSession();

        Connection conn = database.getConnection();
        try {
            try (PreparedStatement ps = conn.prepareStatement(getStatsUpsertSQL())) {
                ps.setString(1, stats.getPlayerName());
                ps.setInt(2, stats.getPlayersKilled());
                ps.setInt(3, stats.getDeaths());
                ps.setLong(4, stats.getFirstJoin());
                ps.setLong(5, stats.getLastJoin());
                ps.setLong(6, stats.getTimePlayed());
                ps.executeUpdate();
            }

            saveMap(conn, stats, "mobs", stats.getKilledMobs());
            saveMap(conn, stats, "blocks", stats.getBrokenBlocks());
            saveMap(conn, stats, "placed", stats.getPlacedBlocks());
            saveMap(conn, stats, "crafts", stats.getCraftedItems());
            saveMap(conn, stats, "used", stats.getUsedItems());
            saveMap(conn, stats, "picked", stats.getPickedUpItems());
            saveMap(conn, stats, "pots", stats.getPots());
            saveMap(conn, stats, "armorstand", stats.getArmorStands());
            saveMap(conn, stats, "food", stats.getFoods());
            saveMap(conn, stats, "farmlands", stats.getFarmlands());
            saveMap(conn, stats, "grasspaths", stats.getGrassPaths());
            saveMap(conn, stats, "planted", stats.getPlanted());

            saveBrokenItems(conn, stats);
            savePotions(conn, stats);

        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to save stats for " + name + ": " + e.getMessage());
        }

        if (removeFromMemory) activeStats.remove(name.toLowerCase());
    }

    private void saveMap(Connection conn, PlayerStats stats, String type, Map<String, Integer> sessionMap) throws SQLException {
        if (sessionMap.isEmpty()) return;
        try (PreparedStatement ps = conn.prepareStatement(getDetailsUpsertSQL())) {
            for (Map.Entry<String, Integer> entry : sessionMap.entrySet()) {
                ps.setString(1, stats.getPlayerName());
                ps.setString(2, type);
                ps.setString(3, entry.getKey());
                ps.setInt(4, entry.getValue());
                ps.addBatch();
            }
            ps.executeBatch();
        }
        stats.applySessionToDbTotal(type, sessionMap);
    }

    private void saveBrokenItems(Connection conn, PlayerStats stats) throws SQLException {
        Map<String, Integer> sessionMap = stats.getBrokenItems();
        if (sessionMap.isEmpty()) return;
        try (PreparedStatement ps = conn.prepareStatement(getBrokenItemsUpsertSQL())) {
            for (Map.Entry<String, Integer> entry : sessionMap.entrySet()) {
                String[] parts = entry.getKey().split("@");
                ps.setString(1, stats.getPlayerName());
                ps.setString(2, parts[0]);
                ps.setString(3, parts.length > 1 ? parts[1] : "NONE");
                ps.setInt(4, entry.getValue());
                ps.addBatch();
            }
            ps.executeBatch();
        }
        stats.applySessionToDbTotal("broken_items", sessionMap);
    }

    private void savePotions(Connection conn, PlayerStats stats) throws SQLException {
        Map<String, Integer> sessionMap = stats.getPotions();
        if (sessionMap.isEmpty()) return;

        String sql = getPotionUpsertSQL();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Map.Entry<String, Integer> entry : sessionMap.entrySet()) {
                String[] parts = entry.getKey().split("@");
                ps.setString(1, stats.getPlayerName());
                ps.setString(2, parts[0]);
                ps.setString(3, parts.length > 1 ? parts[1] : "NONE");
                ps.setInt(4, entry.getValue());
                ps.addBatch();
            }
            ps.executeBatch();
        }
        stats.applySessionToDbTotal("potions", sessionMap);
    }

    private String getPotionUpsertSQL() {
        String type = plugin.getConfig().getString("storage-type", "sqlite").toLowerCase();
        if (type.equals("mysql") || type.equals("mariadb")) {
            return "INSERT INTO player_potion_use (name, item_type, effects, amount) VALUES (?,?,?,?) " +
                    "ON DUPLICATE KEY UPDATE amount = amount + VALUES(amount)";
        }
        return "INSERT INTO player_potion_use (name, item_type, effects, amount) VALUES (?,?,?,?) " +
                "ON CONFLICT(name, item_type, effects) DO UPDATE SET amount = amount + excluded.amount";
    }

    private String getStatsUpsertSQL() {
        String type = plugin.getConfig().getString("storage-type", "sqlite").toLowerCase();
        if (type.equals("mysql") || type.equals("mariadb")) {
            return "INSERT INTO player_stats (name, playersKilled, deaths, firstJoin, lastJoin, timePlayed) VALUES (?,?,?,?,?,?) ON DUPLICATE KEY UPDATE playersKilled=VALUES(playersKilled), deaths=VALUES(deaths), lastJoin=VALUES(lastJoin), timePlayed=VALUES(timePlayed)";
        }
        return "INSERT INTO player_stats (name, playersKilled, deaths, firstJoin, lastJoin, timePlayed) VALUES (?,?,?,?,?,?) ON CONFLICT(name) DO UPDATE SET playersKilled=excluded.playersKilled, deaths=excluded.deaths, lastJoin=excluded.lastJoin, timePlayed=excluded.timePlayed";
    }

    private String getDetailsUpsertSQL() {
        String type = plugin.getConfig().getString("storage-type", "sqlite").toLowerCase();
        if (type.equals("mysql") || type.equals("mariadb")) {
            return "INSERT INTO player_details (name, type, key_name, amount) VALUES (?,?,?,?) ON DUPLICATE KEY UPDATE amount = amount + VALUES(amount)";
        }
        return "INSERT INTO player_details (name, type, key_name, amount) VALUES (?,?,?,?) ON CONFLICT(name, type, key_name) DO UPDATE SET amount = amount + excluded.amount";
    }

    private String getBrokenItemsUpsertSQL() {
        String type = plugin.getConfig().getString("storage-type", "sqlite").toLowerCase();
        if (type.equals("mysql") || type.equals("mariadb")) {
            return "INSERT INTO player_broken_items (name, item_type, enchantments, amount) VALUES (?,?,?,?) ON DUPLICATE KEY UPDATE amount = amount + VALUES(amount)";
        }
        return "INSERT INTO player_broken_items (name, item_type, enchantments, amount) VALUES (?,?,?,?) ON CONFLICT(name, item_type, enchantments) DO UPDATE SET amount = amount + excluded.amount";
    }

    public PlayerStats getStats(String name) {
        return activeStats.get(name.toLowerCase());
    }

    public void saveAll(boolean remove) {
        new ArrayList<>(activeStats.keySet()).forEach(n -> savePlayer(n, remove));
    }

    private final Set<String> trackedBlocks = new HashSet<>();
    private final Set<String> trackedBlocksPlace = new HashSet<>();
    private final Set<String> trackedMobs = new HashSet<>();
    private final Set<String> trackedItems = new HashSet<>();
    private final Set<String> trackedPicked = new HashSet<>();
    private final Set<String> trackedUsed = new HashSet<>();
    private boolean trackAllBlocksPlace = false;
    private boolean trackAllBlocks = false;
    private boolean trackAllMobs = false;
    private boolean trackAllItems = false;
    private boolean trackAllPicked = false;
    private boolean trackAllUsed = false;

    public void loadConfigData(FileConfiguration config) {
        // Блоки
        trackedBlocks.clear();
        List<String> blocks = config.getStringList("tracked-blocks");
        trackAllBlocks = blocks.stream().anyMatch(s -> s.equalsIgnoreCase("ALL"));
        blocks.forEach(s -> trackedBlocks.add(s.toUpperCase()));

        // Блоки 2
        trackedBlocksPlace.clear();
        List<String> blocksPlace = config.getStringList("tracked-blocks-place");
        trackAllBlocksPlace = blocksPlace.stream().anyMatch(s -> s.equalsIgnoreCase("ALL"));
        blocksPlace.forEach(s -> trackedBlocksPlace.add(s.toUpperCase()));

        // Мобы
        trackedMobs.clear();
        List<String> mobs = config.getStringList("tracked-mobs");
        trackAllMobs = mobs.stream().anyMatch(s -> s.equalsIgnoreCase("ALL"));
        mobs.forEach(s -> trackedMobs.add(s.toUpperCase()));

        // Крафт
        trackedItems.clear();
        List<String> crafts = config.getStringList("tracked-craft-items");
        trackAllItems = crafts.stream().anyMatch(s -> s.equalsIgnoreCase("ALL"));
        crafts.forEach(s -> trackedItems.add(s.toUpperCase()));

        // Поднятые предметы
        trackedPicked.clear();
        List<String> picked = config.getStringList("tracked-picked-items");
        trackAllPicked = picked.stream().anyMatch(s -> s.equalsIgnoreCase("ALL"));
        picked.forEach(s -> trackedPicked.add(s.toUpperCase()));

        // Использованные предметы
        trackedUsed.clear();
        List<String> used = config.getStringList("tracked-used-items");
        trackAllUsed = used.stream().anyMatch(s -> s.equalsIgnoreCase("ALL"));
        used.forEach(s -> trackedUsed.add(s.toUpperCase()));
    }

    public boolean isTrackedBlock(String materialName) {
        return trackAllBlocks || trackedBlocks.contains(materialName);
    }

    public boolean isTrackedBlockPlace(String materialName) {
        return trackAllBlocksPlace || trackedBlocksPlace.contains(materialName);
    }

    public boolean isTrackedMob(String mobName) {
        return trackAllMobs || trackedMobs.contains(mobName);
    }

    public boolean isTrackedItem(String itemName) {
        return trackAllItems || trackedItems.contains(itemName);
    }

    public boolean isTrackedPicked(String itemName) {
        return trackAllPicked || trackedPicked.contains(itemName);
    }

    public boolean isTrackedUsed(String itemName) {
        return trackAllUsed || trackedUsed.contains(itemName);
    }


    public PlayerStats getOfflineStats(String name) {
        if (name == null) return null;
        name = name.toLowerCase();

        if (activeStats.containsKey(name)) {
            return activeStats.get(name);
        }

        PlayerStats stats = new PlayerStats(name);
        try (Connection conn = database.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM player_stats WHERE name = ?")) {

            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stats.setPlayersKilled(rs.getInt("playersKilled"));
                    stats.setDeaths(rs.getInt("deaths"));
                    stats.setFirstJoin(rs.getLong("firstJoin"));
                    stats.setLastJoin(rs.getLong("lastJoin"));
                    stats.setTimePlayed(rs.getLong("timePlayed"));

                    loadPlayerDetails(name, stats);
                    return stats;
                }
            }
        } catch (SQLException e) {
            String errorFormat = plugin.getMessages().getString("error-load-offline-player", "[OFFLINE LOAD ERROR] {player} {error}");
            String errorMessage = errorFormat.replace("{player}", name).replace("{error}", e.getMessage());

            plugin.getLogger().severe("[OFFLINE LOAD ERROR] " + errorMessage);
        }

        return null;
    }
}