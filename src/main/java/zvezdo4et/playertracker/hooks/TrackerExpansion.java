package zvezdo4et.playertracker.hooks;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import zvezdo4et.playertracker.PlayerTracker;
import zvezdo4et.playertracker.models.PlayerStats;

public class TrackerExpansion extends PlaceholderExpansion {

    private final PlayerTracker plugin;

    public TrackerExpansion(PlayerTracker plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getAuthor() {
        return "zvezdo4et";
    }

    @Override
    public @NotNull String getIdentifier() {
        return "tracker";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null || player.getName() == null) return "0";

        PlayerStats stats = plugin.getStatsManager().getOfflineStats(player.getName());

        if (stats == null) return "0";

        String[] parts = params.split("_", 2);
        if (parts.length < 2) return null;

        String category = parts[0].toLowerCase();
        String key = parts[1].toUpperCase();

        switch (category) {
            case "deaths" -> { return String.valueOf(stats.getDeaths()); }
            case "kills" -> { return String.valueOf(stats.getPlayersKilled()); }
            case "time" -> {
                long seconds = stats.getTimePlayed();
                if (key.equals("TOTAL") || key.equals("FORMATTED")) {
                    return formatTime(seconds);
                }
                return String.valueOf(seconds);
            }
            case "balance" -> {
                return String.format("%.2f", stats.getBalance());
            }
        }

        if (isValidCategory(category)) {
            if (key.equalsIgnoreCase("ALL")) {
                return String.valueOf(stats.getCombinedMap(category).values().stream()
                        .mapToInt(Integer::intValue).sum());
            } else {
                return String.valueOf(stats.getTotal(category, key));
            }
        }

        return "0";
    }

    private boolean isValidCategory(String category) {
        return switch (category) {
            case "mobs", "blocks", "placed", "crafts", "used", "picked", "food",
                 "armorstand", "pots", "potions", "broken_items", "farmlands",
                 "grasspaths", "planted" -> true;
            default -> false;
        };
    }

    private String formatTime(long seconds) {
        if (seconds <= 0) return "0м.";

        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("д. ");
        if (hours > 0) sb.append(hours).append("ч. ");
        if (minutes > 0 || sb.length() == 0) sb.append(minutes).append("м.");

        return sb.toString().trim();
    }
}