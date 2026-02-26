package zvezdo4et.playertracker.models;

import zvezdo4et.playertracker.hooks.EconomyHook;

import java.util.HashMap;
import java.util.Map;

public class PlayerStats {

    private final String playerName;

    private int playersKilled = 0;
    private int deaths = 0;
    private long firstJoin;
    private long lastJoin;
    private long timePlayed;
    private final Map<String, Long> lastKilledPlayers = new HashMap<>();

    private final Map<String, Integer> sessionKilledMobs = new HashMap<>();
    private final Map<String, Integer> sessionBrokenBlocks = new HashMap<>();
    private final Map<String, Integer> sessionPlacedBlocks = new HashMap<>();
    private final Map<String, Integer> sessionCraftedItems = new HashMap<>();
    private final Map<String, Integer> sessionUsedItems = new HashMap<>();
    private final Map<String, Integer> sessionPickedUpItems = new HashMap<>();
    private final Map<String, Integer> sessionPot = new HashMap<>();
    private final Map<String, Integer> sessionFood = new HashMap<>();
    private final Map<String, Integer> sessionArmorStand = new HashMap<>();
    private final Map<String, Integer> sessionPotions = new HashMap<>();
    private final Map<String, Integer> sessionBrokenItems = new HashMap<>();
    private final Map<String, Integer> sessionFarmlands = new HashMap<>();
    private final Map<String, Integer> sessionGrassPaths = new HashMap<>();
    private final Map<String, Integer> sessionPlanted = new HashMap<>();

    private final Map<String, Map<String, Integer>> dbTotalStats = new HashMap<>();
    private transient long sessionStart;

    public PlayerStats(String playerName) {
        this.playerName = playerName;
        long now = System.currentTimeMillis();
        this.firstJoin = now;
        this.lastJoin = now;
        this.sessionStart = now;
        this.timePlayed = 0;
    }

    public void setDbTotalStat(String type, String key, int amount) {
        dbTotalStats.computeIfAbsent(type, k -> new HashMap<>()).put(key, amount);
    }

    public int getTotal(String type, String key) {
        int sessionVal = getSessionMap(type).getOrDefault(key, 0);
        int dbVal = dbTotalStats.containsKey(type) ? dbTotalStats.get(type).getOrDefault(key, 0) : 0;
        return dbVal + sessionVal;
    }

    public void addStat(Map<String, Integer> statMap, String key) {
        statMap.put(key, statMap.getOrDefault(key, 0) + 1);
    }
    public void addBrokenItem(String material, String enchants) {
        String key = material + "@" + enchants;
        sessionBrokenItems.put(key, sessionBrokenItems.getOrDefault(key, 0) + 1);
    }

    public void updateSession() {
        long now = System.currentTimeMillis();
        this.timePlayed += (now - sessionStart) / 1000;
        this.lastJoin = now;
        this.sessionStart = now;
    }

    public void applySessionToDbTotal(String type, Map<String, Integer> sessionMap) {
        sessionMap.forEach((key, value) -> {
            int currentDb = dbTotalStats.computeIfAbsent(type, k -> new HashMap<>()).getOrDefault(key, 0);
            dbTotalStats.get(type).put(key, currentDb + value);
        });
        sessionMap.clear();
    }

    public Map<String, Integer> getSessionMap(String type) {
        return switch (type) {
            case "mobs" -> sessionKilledMobs;
            case "blocks" -> sessionBrokenBlocks;
            case "placed" -> sessionPlacedBlocks;
            case "crafts" -> sessionCraftedItems;
            case "used" -> sessionUsedItems;
            case "picked" -> sessionPickedUpItems;
            case "food" -> sessionFood;
            case "armorstand" -> sessionArmorStand;
            case "pots" -> sessionPot;
            case "potions" -> sessionPotions;
            case "broken_items" -> sessionBrokenItems;
            case "farmlands" -> sessionFarmlands;
            case "grasspaths" -> sessionGrassPaths;
            case "planted" -> sessionPlanted;
            default -> new HashMap<>();
        };
    }

    public String getPlayerName() { return playerName; }
    public int getPlayersKilled() { return playersKilled; }
    public void addPlayerKill() { this.playersKilled++; }
    public void setPlayersKilled(int pk) { this.playersKilled = pk; }
    public int getDeaths() { return deaths; }
    public void addDeath() { this.deaths++; }
    public void setDeaths(int d) { this.deaths = d; }
    public long getFirstJoin() { return firstJoin; }
    public void setFirstJoin(long f) { this.firstJoin = f; }
    public long getLastJoin() { return lastJoin; }
    public void setLastJoin(long l) { this.lastJoin = l; }
    public long getTimePlayed() { return timePlayed; }
    public void setTimePlayed(long t) { this.timePlayed = t; }
    public long getLastKillTimestamp(String victimName) { return lastKilledPlayers.getOrDefault(victimName.toLowerCase(), 0L); }
    public void setLastKillTimestamp(String victimName, long timestamp) { lastKilledPlayers.put(victimName.toLowerCase(), timestamp); }
    public void addPotionStat(String itemType, String effects) {
        String key = itemType + "@" + effects;
        sessionPotions.put(key, sessionPotions.getOrDefault(key, 0) + 1);
    }
    public double getBalance() {  return EconomyHook.getBalance(this.playerName);    }

    public Map<String, Integer> getKilledMobs() { return sessionKilledMobs; }
    public Map<String, Integer> getBrokenBlocks() { return sessionBrokenBlocks; }
    public Map<String, Integer> getPlacedBlocks() { return sessionPlacedBlocks; }
    public Map<String, Integer> getCraftedItems() { return sessionCraftedItems; }
    public Map<String, Integer> getUsedItems() { return sessionUsedItems; }
    public Map<String, Integer> getPickedUpItems() { return sessionPickedUpItems; }
    public Map<String, Integer> getPots() { return sessionPot; }
    public Map<String, Integer> getFoods() { return sessionFood; }
    public Map<String, Integer> getArmorStands() { return sessionArmorStand; }
    public Map<String, Integer> getPotions() { return sessionPotions; }
    public Map<String, Integer> getBrokenItems() { return sessionBrokenItems; }
    public Map<String, Integer> getFarmlands() { return sessionFarmlands; }
    public Map<String, Integer> getGrassPaths() { return sessionGrassPaths; }
    public Map<String, Integer> getPlanted() { return sessionPlanted; }

    public Map<String, Integer> getCombinedMap(String type) {
        Map<String, Integer> combined = new HashMap<>(dbTotalStats.getOrDefault(type, new HashMap<>()));
        getSessionMap(type).forEach((k, v) -> combined.put(k, combined.getOrDefault(k, 0) + v));
        return combined;
    }

}