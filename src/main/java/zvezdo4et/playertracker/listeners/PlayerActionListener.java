package zvezdo4et.playertracker.listeners;


import org.bukkit.Location;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import zvezdo4et.playertracker.PlayerTracker;
import zvezdo4et.playertracker.models.InventorySerializer;
import zvezdo4et.playertracker.models.MenuHolder;

import java.util.List;

public class PlayerActionListener implements Listener {
    private final PlayerTracker plugin;
    private final org.bukkit.NamespacedKey dateKey;
    public PlayerActionListener(PlayerTracker plugin) {
        this.plugin = plugin;
        this.dateKey = new org.bukkit.NamespacedKey(plugin, "inventory_date");
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent e) {
        boolean isEnabled = plugin.getConfig().getBoolean("enable-join-logs", true);
        boolean isEnabled2 = plugin.getConfig().getBoolean("enable-save-inventory", true);
        if (isEnabled) {
            String name = e.getPlayer().getName();
            String ip = e.getPlayer().getAddress().getAddress().getHostAddress();
            plugin.getLogManager().logJoin(name, ip);
        }
        if (isEnabled2) {
            plugin.getLogManager().logSaveInventory(e.getPlayer());
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent e) {
        boolean isEnabled = plugin.getConfig().getBoolean("enable-quit-logs", true);
        if (!isEnabled) return;
        String name = e.getPlayer().getName();
        String ip = e.getPlayer().getAddress().getAddress().getHostAddress();
        plugin.getLogManager().logQuit(name, ip);
    }

    @EventHandler
    public void onPlayerCommand(PlayerCommandPreprocessEvent e) {
        boolean isEnabled = plugin.getConfig().getBoolean("enable-cmd-logs", true);
        if (!isEnabled) return;

        String name = e.getPlayer().getName();
        String message = e.getMessage();
        String command = message.split(" ")[0].toLowerCase(); // Берем только саму команду до первого пробела
        if (command.equals("/reg") || message.startsWith("/log") || command.equals("/l") || command.equals("/login") || message.startsWith("/register")) {
            return;
        }


        // Реализация ignore
        java.util.List<String> ignored = plugin.getConfig().getStringList("ignore-commands");
        for (String ignoredCmd : ignored) {
            if (command.equalsIgnoreCase(ignoredCmd)) {
                return;
            }
        }

        plugin.getLogManager().logCommand(name, message);
    }

    @EventHandler
    public void onPlayerTeleport(PlayerTeleportEvent e) {
        boolean isEnabled = plugin.getConfig().getBoolean("enable-teleport-logs", true);
        if (!isEnabled) return;
        String name = e.getPlayer().getName();
        Location from = e.getFrom();
        String worldFrom = from.getWorld().toString();
        String xFrom = String.valueOf(from.getX());
        String yFrom =  String.valueOf(from.getY());
        String zFrom =  String.valueOf(from.getZ());
        Location to = e.getTo();
        String worldTo = String.valueOf(to.getWorld());
        String xTo = String.valueOf(to.getX());
        String yTo = String.valueOf(to.getY());
        String zTo = String.valueOf(to.getZ());
        PlayerTeleportEvent.TeleportCause cause = e.getCause();

        // Реализация ignore
        List<String> ignored = plugin.getConfig().getStringList("ignore-teleport-cause");
        for (String ignoredTp : ignored) {
            if (cause.toString().equalsIgnoreCase(ignoredTp)) {
                return;
            }
        }
        
        plugin.getLogManager().logTeleport(name, cause.toString(), worldFrom, xFrom, yFrom, zFrom, worldTo, xTo, yTo, zTo);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (e.getClickedInventory() == null) return;
        if (!(e.getInventory().getHolder() instanceof MenuHolder)) return;
        MenuHolder holder = (MenuHolder) e.getInventory().getHolder();

        if (holder.getMenuId() == 1) {
            e.setCancelled(true);
            return;
        }

        if (holder.getMenuId() != 0) return;
        e.setCancelled(true);

        if (e.getCurrentItem() == null || e.getCurrentItem().getType() == Material.AIR) return;

        Player admin = (Player) e.getWhoClicked();
        ItemStack clicked = e.getCurrentItem();

        String targetName = holder.getTargetName();
        int currentPage = holder.getPage();
        int slot = e.getRawSlot();

        // Клик по стрелке ВПЕРЕД
        if (slot == 53 && e.getCurrentItem().getType() == Material.ARROW) {
            plugin.getCommandManager().openHistoryGUI(admin, targetName, currentPage + 1);
            return;
        }

        // Клик по стрелке НАЗАД
        if (slot == 45 && e.getCurrentItem().getType() == Material.ARROW) {
            plugin.getCommandManager().openHistoryGUI(admin, targetName, currentPage - 1);
            return;
        }

        // Клик по Эндер-сундуку
        if (clicked.getType() == Material.ENDER_CHEST && clicked.hasItemMeta()) {
            String date = clicked.getItemMeta().getPersistentDataContainer().get(dateKey, org.bukkit.persistence.PersistentDataType.STRING);
            if (date != null) {
                openSnapshot(admin, targetName, date);
            }
        }
    }

    private void openSnapshot(Player admin, String target, String date) {

        java.io.File dataFile = new java.io.File(plugin.getDataFolder(), "inventories/" + target + ".yml");
        org.bukkit.configuration.file.FileConfiguration data = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(dataFile);

        String base64 = data.getString("inventory." + date);

        if (base64 != null) {
            ItemStack[] items = InventorySerializer.itemStackArrayFromBase64(base64);

            String title = plugin.getMessages().getString("inventory-title-logs", "&0{player} [{date}]");
            title = org.bukkit.ChatColor.translateAlternateColorCodes('&', title);
            title = title.replace("{player}", target).replace("{date}", String.valueOf(date));
            org.bukkit.inventory.Inventory snapshotInv = org.bukkit.Bukkit.createInventory(new MenuHolder(1), 54, title);
            snapshotInv.setContents(items);

            admin.openInventory(snapshotInv);
        }
    }

}
