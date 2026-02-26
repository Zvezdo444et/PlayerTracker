package zvezdo4et.playertracker.commands;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import zvezdo4et.playertracker.PlayerTracker;
import zvezdo4et.playertracker.models.MenuHolder;
import zvezdo4et.playertracker.models.PlayerStats;

import java.util.*;
import java.util.stream.Collectors;

public class CommandManager implements CommandExecutor, TabCompleter {
    private final PlayerTracker plugin;
    private final org.bukkit.NamespacedKey dateKey;
    public CommandManager(PlayerTracker plugin) {
        this.plugin = plugin;
        this.dateKey = new org.bukkit.NamespacedKey(plugin, "inventory_date");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (command.getName().equalsIgnoreCase("tracker")) {
            if (args.length == 0) {
                String rawFormat = plugin.getMessages().getString("using-tracker-cmd", "&6Using: &e/tracker [reload/stats]");
                String coloredFormat = org.bukkit.ChatColor.translateAlternateColorCodes('&', rawFormat);
                sender.sendMessage(coloredFormat);
                return true;
            }
            if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
                if (!sender.hasPermission("playertracker.admin")) {
                    String rawFormat = plugin.getMessages().getString("dont-have-permission", "&cYou don't have permission!");
                    String coloredFormat = org.bukkit.ChatColor.translateAlternateColorCodes('&', rawFormat);
                    sender.sendMessage(coloredFormat);
                    return true;
                }

                plugin.reloadPlugin();
                String rawFormat = plugin.getMessages().getString("plugin-reload", "&aConfig successfully reload!");
                String coloredFormat = org.bukkit.ChatColor.translateAlternateColorCodes('&', rawFormat);
                sender.sendMessage(coloredFormat);
                return true;
            }
        }

        if (command.getName().equalsIgnoreCase("invhist")) {
            if (!sender.hasPermission("playertracker.invhist.moder")) {
                String rawFormat = plugin.getMessages().getString("dont-have-permission", "&cYou don't have permission!");
                String coloredFormat = org.bukkit.ChatColor.translateAlternateColorCodes('&', rawFormat);
                sender.sendMessage(coloredFormat);
                return true;
            }

            if (args.length == 0) {
                String rawFormat = plugin.getMessages().getString("using-invhist-cmd", "&6Using: &e/invhist <nickname>");
                String coloredFormat = org.bukkit.ChatColor.translateAlternateColorCodes('&', rawFormat);
                sender.sendMessage(coloredFormat);
                return true;
            }

            String targetName = args[0];
            showHistory(sender, targetName);
            return true;
        }

        if (args.length < 3) {
            String rawFormat = plugin.getMessages().getString("using-tracker-stats-cmd", "&6Using: &e/tracker stats &3<player> &e<category> [key/all]");
            String coloredFormat = org.bukkit.ChatColor.translateAlternateColorCodes('&', rawFormat);
            sender.sendMessage(coloredFormat);
            return true;
        }
        String targetName = args[1].toLowerCase();
        String category = args[2].toLowerCase();
        PlayerStats stats = plugin.getStatsManager().getStats(targetName);

        if (stats == null) {
            stats = plugin.getStatsManager().getOfflineStats(targetName);
        }
        if (stats == null) {
            String rawFormat = plugin.getMessages().getString("player-not-found-stats", "&cPlayer &e{player} &cnot found in database.");
            String message = rawFormat.replace("{player}", targetName);
            String coloredFormat = org.bukkit.ChatColor.translateAlternateColorCodes('&', message);
            sender.sendMessage(coloredFormat);
            return true;
        }
        switch (category) {
            case "deaths":
                String rawFormat = plugin.getMessages().getString("output-death-stats", "&6Death &e{player}&7: &f{stats}");
                String message = rawFormat.replace("{player}", targetName).replace("{stats}", String.valueOf(stats.getDeaths()));
                String coloredFormat = org.bukkit.ChatColor.translateAlternateColorCodes('&', message);
                sender.sendMessage(coloredFormat);
                break;
            case "kills":
                String rawFormat2 = plugin.getMessages().getString("output-kills-stats", "&Kills &e{player}&7: &f{stats}");
                String message2 = rawFormat2.replace("{player}", targetName).replace("{stats}", String.valueOf(stats.getPlayersKilled()));
                String coloredFormat2 = org.bukkit.ChatColor.translateAlternateColorCodes('&', message2);
                sender.sendMessage(coloredFormat2);
                break;
            default:
                handleMapStats(sender, stats, category, args);
                break;
        }

        return true;
    }

    private void showHistory(CommandSender sender, String nickname) {

        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be executed by the player.");
            return;
        }

        openHistoryGUI((Player) sender, nickname, 0);

    }

    public void openHistoryGUI(Player admin, String targetName, int page) {
        java.io.File dataFile = new java.io.File(plugin.getDataFolder() + "/inventories", targetName + ".yml");

        if (!dataFile.exists()) {
            String rawFormat = plugin.getMessages().getString("inventory-not-found", "&cPlayer data for {player} not found.");
            String message = rawFormat.replace("{player}", targetName);
            String coloredFormat = org.bukkit.ChatColor.translateAlternateColorCodes('&', message);
            admin.sendMessage(coloredFormat);
            return;
        }

        org.bukkit.configuration.file.FileConfiguration data = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(dataFile);

        org.bukkit.configuration.ConfigurationSection section = data.getConfigurationSection("inventory");

        if (section == null || section.getKeys(false).isEmpty()) {
            String rawFormat = plugin.getMessages().getString("inventory-empty", "&cPlayer {player} has no saved inventories.");
            String message = rawFormat.replace("{player}", targetName);
            String coloredFormat = org.bukkit.ChatColor.translateAlternateColorCodes('&', message);
            admin.sendMessage(coloredFormat);
            return;
        }

        List<String> keys = new ArrayList<>(section.getKeys(false));
        String title = plugin.getMessages().getString("inventory-title-pages", "History: {player} Page: {page}");
        title = org.bukkit.ChatColor.translateAlternateColorCodes('&', title);
        title = title.replace("{player}", targetName).replace("{page}", String.valueOf(page + 1));

        MenuHolder holder = new MenuHolder(0, targetName, page);
        Inventory gui = Bukkit.createInventory(holder, 54, title);

        renderItems(gui, keys, page);

        admin.openInventory(gui);
    }

    private void renderItems(Inventory gui, List<String> keys, int page) {
        int itemsPerPage = 45;
        int start = page * itemsPerPage;
        int end = Math.min(start + itemsPerPage, keys.size());

        for (int i = start; i < end; i++) {
            String date = keys.get(i);
            ItemStack item = new ItemStack(Material.ENDER_CHEST);
            ItemMeta meta = item.getItemMeta();

            if (meta != null) {
                String title = plugin.getMessages().getString("inventory-dates-name", "&6Entry from: &e{date}");
                title = org.bukkit.ChatColor.translateAlternateColorCodes('&', title);
                title = title.replace("{date}", String.valueOf(date));
                meta.setDisplayName(title);

                List<String> rawLore = plugin.getMessages().getStringList("inventory-dates-lore");
                List<String> coloredLore = new ArrayList<>();
                for (String line : rawLore) {
                    coloredLore.add(org.bukkit.ChatColor.translateAlternateColorCodes('&', line));
                }

                meta.setLore(coloredLore);
                meta.getPersistentDataContainer().set(dateKey, org.bukkit.persistence.PersistentDataType.STRING, date);
                item.setItemMeta(meta);
            }
            gui.addItem(item);
        }

        ItemStack pane = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta paneMeta = pane.getItemMeta();
        if (paneMeta != null) {
            paneMeta.setDisplayName(" ");
            pane.setItemMeta(paneMeta);
        }

        for (int i = 45; i < 54; i++) {
            gui.setItem(i, pane);
        }

        if (page > 0) {
            String name = plugin.getMessages().getString("inventory-back-btn-name", "&c« Back (Page {page})");
            name = org.bukkit.ChatColor.translateAlternateColorCodes('&', name);
            name = name.replace("{page}", String.valueOf(page));
            gui.setItem(45, createNavButton(Material.ARROW, name));
        }


        if (end < keys.size()) {
            String name = plugin.getMessages().getString("inventory-forward-btn-name", "&aNext (Page {page}) »");
            name = org.bukkit.ChatColor.translateAlternateColorCodes('&', name);
            name = name.replace("{page}", String.valueOf(page + 2));
            gui.setItem(53, createNavButton(Material.ARROW, name));
        }
    }

    private ItemStack createNavButton(Material material, String name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            item.setItemMeta(meta);
        }
        return item;
    }

    private void handleMapStats(CommandSender sender, PlayerStats stats, String category, String[] args) {
        Map<String, Integer> combinedMap = stats.getCombinedMap(category);

        if (combinedMap.isEmpty()) {
            String rawFormat = plugin.getMessages().getString("data-for-category-not-found-stats", "&cNo data found for this: &e{category} &ccategory.");
            String message = rawFormat.replace("{category}", category);
            String coloredFormat = org.bukkit.ChatColor.translateAlternateColorCodes('&', message);
            sender.sendMessage(coloredFormat);
            return;
        }

        if (args.length == 3 || (args.length > 3 && args[3].equalsIgnoreCase("all"))) {
            String rawFormat = plugin.getMessages().getString("output-statistics-for-category-stats", "&8--- &6Statistics: &e{category} &8---");
            String message = rawFormat.replace("{category}", category);
            String coloredFormat = org.bukkit.ChatColor.translateAlternateColorCodes('&', message);
            sender.sendMessage(coloredFormat);

            long grandTotal = 0;

            List<Map.Entry<String, Integer>> sortedEntries = combinedMap.entrySet().stream()
                    .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                    .collect(Collectors.toList());

            for (Map.Entry<String, Integer> entry : sortedEntries) {
                String rawFormat2 = plugin.getMessages().getString("output-data-for-category-stats", " &7• &e{key}&7: &f{value}");
                String message2 = rawFormat2.replace("{key}", entry.getKey()).replace("{value}", String.valueOf(entry.getValue()));
                String coloredFormat2 = org.bukkit.ChatColor.translateAlternateColorCodes('&', message2);
                sender.sendMessage(coloredFormat2);
                grandTotal += entry.getValue();
            }
            String rawFormat3 = plugin.getMessages().getString("output-data-for-total-category-stats", "&8>> &6Total in category &e{category}&7: &f{value}");
            String message3 = rawFormat3.replace("{category}", category).replace("{value}", String.valueOf(grandTotal));
            String coloredFormat3 = org.bukkit.ChatColor.translateAlternateColorCodes('&', message3);
            sender.sendMessage(coloredFormat3);
        }
        else {
            String key = args[3].toUpperCase();
            int total = combinedMap.getOrDefault(key, 0);

            if (total == 0 && !combinedMap.containsKey(key)) {
                String rawFormat = plugin.getMessages().getString("key-not-found-in-category-stats", "&cKey '&e{key} &c' not found in category '&e{category}&c'.");
                String message = rawFormat.replace("{key}", key).replace("{category}", category);
                String coloredFormat = org.bukkit.ChatColor.translateAlternateColorCodes('&', message);
                sender.sendMessage(coloredFormat);
            } else {
                String rawFormat = plugin.getMessages().getString("output-category-key-stats", "&6{category} &e{key}&7: &f{value}");
                String message = rawFormat.replace("{category}", category).replace("{key}", key).replace("{value}", String.valueOf(total));
                String coloredFormat = org.bukkit.ChatColor.translateAlternateColorCodes('&', message);
                sender.sendMessage(coloredFormat);
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && command.getName().equalsIgnoreCase("tracker")) return Arrays.asList("stats", "reload");

        if (args.length == 2) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList());
        }

        if (args.length == 3) {
            return Arrays.asList("deaths", "kills", "mobs", "blocks", "placed", "crafts", "used",
                    "picked", "food", "armorstand", "pots", "potions",
                    "broken_items", "farmlands", "grasspaths", "planted");
        }

        if (args.length == 4) {
            String category = args[2].toLowerCase();
            PlayerStats stats = plugin.getStatsManager().getStats(args[1]);
            if (stats != null) {
                List<String> keys = new ArrayList<>(stats.getCombinedMap(category).keySet());
                keys.add("all");
                return keys.stream()
                        .filter(s -> s.toLowerCase().startsWith(args[3].toLowerCase()))
                        .collect(Collectors.toList());
            }
        }

        return Collections.emptyList();
    }
}
