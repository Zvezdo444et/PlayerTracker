package zvezdo4et.playertracker.storage;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import zvezdo4et.playertracker.PlayerTracker;
import zvezdo4et.playertracker.models.InventorySerializer;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

public class LogManager {
    private final PlayerTracker plugin;

    public LogManager(PlayerTracker plugin) {
        this.plugin = plugin;
    }

    public void logJoin(String nickname, String ip) {
        // 1. Форматируем время
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        boolean isEnabled = plugin.getConfig().getBoolean("use-moscow-format", true);
        if (isEnabled) {
            ZonedDateTime nowMSK = ZonedDateTime.now(ZoneId.of("Europe/Moscow"));
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            time = nowMSK.format(formatter);
        }
        // 2. Получаем строку из message.yml и заменяем {time} и {player}
        String format = plugin.getMessages().getString("join-log-format", "[JOIN] [{time}] {player} [{ip}]");
        String logEntry = format.replace("{time}", time).replace("{player}", nickname).replace("{ip}", ip);

        File logsFolder = new File(plugin.getDataFolder(), "logs");
        File playerFile = new File(logsFolder, nickname + ".txt");

        try (FileWriter fw = new FileWriter(playerFile, true);
             BufferedWriter bw = new BufferedWriter(fw)) {

            bw.write(logEntry);
            bw.newLine();

        } catch (IOException e) {
            // Получаем текст ошибки из конфига
            String errorFormat = plugin.getMessages().getString("error-write-log", "[JOIN ERROR] {player} {error}");
            String errorMessage = errorFormat.replace("{player}", nickname).replace("{error}", e.getMessage());

            plugin.getLogger().severe("[JOIN ERROR] "+ errorMessage);
        }
    }

    public void logQuit(String nickname, String ip) {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        boolean isEnabled = plugin.getConfig().getBoolean("use-moscow-format", true);
        if (isEnabled) {
            ZonedDateTime nowMSK = ZonedDateTime.now(ZoneId.of("Europe/Moscow"));
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            time = nowMSK.format(formatter);
        }
        // 2. Получаем строку из message.yml и заменяем {time} и {player}
        String format = plugin.getMessages().getString("quit-log-format", "[QUIT] [{time}] {player} [{ip}]");
        String logEntry = format.replace("{time}", time).replace("{player}", nickname).replace("{ip}", ip);

        File logsFolder = new File(plugin.getDataFolder(), "logs");
        File playerFile = new File(logsFolder, nickname + ".txt");

        try (FileWriter fw = new FileWriter(playerFile, true);
             BufferedWriter bw = new BufferedWriter(fw)) {

            bw.write(logEntry);
            bw.newLine();

        } catch (IOException e) {
            // Получаем текст ошибки из конфига
            String errorFormat = plugin.getMessages().getString("error-write-log", "[QUIT ERROR] {player} {error}");
            String errorMessage = errorFormat.replace("{player}", nickname).replace("{error}", e.getMessage());

            plugin.getLogger().severe("[QUIT ERROR] " + errorMessage);
        }
    }

    public void logCommand(String nickname, String command) {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        boolean isEnabled = plugin.getConfig().getBoolean("use-moscow-format", true);
        if (isEnabled) {
            ZonedDateTime nowMSK = ZonedDateTime.now(ZoneId.of("Europe/Moscow"));
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            time = nowMSK.format(formatter);
        }

        String format = plugin.getMessages().getString("cmd-log-format", "[COMMAND] [{time}] {player}: {command}");
        String logEntry = format.replace("{time}", time).replace("{player}", nickname).replace("{command}", command);

        File logsFolder = new File(plugin.getDataFolder(), "logs");
        File playerFile = new File(logsFolder, nickname + ".txt");

        try (FileWriter fw = new FileWriter(playerFile, true);
             BufferedWriter bw = new BufferedWriter(fw)) {

            bw.write(logEntry);
            bw.newLine();

        } catch (IOException e) {
            // Получаем текст ошибки из конфига
            String errorFormat = plugin.getMessages().getString("error-write-log", "[COMMAND ERROR] {player} {error}");
            String errorMessage = errorFormat.replace("{player}", nickname).replace("{error}", e.getMessage());

            plugin.getLogger().severe("[COMMAND ERROR] " + errorMessage);
        }

    }

    public void logTeleport(String nickname, String cause, String worldFrom, String xFrom, String yFrom, String zFrom, String worldTo, String xTo, String yTo, String zTo) {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        boolean isEnabled = plugin.getConfig().getBoolean("use-moscow-format", true);
        if (isEnabled) {
            ZonedDateTime nowMSK = ZonedDateTime.now(ZoneId.of("Europe/Moscow"));
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            time = nowMSK.format(formatter);
        }

        String format = plugin.getMessages().getString("tp-log-format", "[TELEPORT] [{time}] {player}: from {worldFrom}, x={xF}, y={yF}, z={zF} to {worldTo}, x={xTo}, y={yTo}, z={zTo}, cause: {cause}");
        String logEntry = format.replace("{time}", time).replace("{player}", nickname).replace("{worldFrom}", worldFrom).replace("{xF}", xFrom).replace("{yF}", yFrom).replace("{zF}", zFrom).replace("{worldTo}", worldTo).replace("{xTo}", xTo).replace("{yTo}", yTo).replace("{zTo}", zTo).replace("{cause}", cause);

        File logsFolder = new File(plugin.getDataFolder(), "logs");
        File playerFile = new File(logsFolder, nickname + ".txt");

        try (FileWriter fw = new FileWriter(playerFile, true);
             BufferedWriter bw = new BufferedWriter(fw)) {

            bw.write(logEntry);
            bw.newLine();

        } catch (IOException e) {
            String errorFormat = plugin.getMessages().getString("error-write-log", "[TELEPORT ERROR] {player} {error}");
            String errorMessage = errorFormat.replace("{player}", nickname).replace("{error}", e.getMessage());

            plugin.getLogger().severe("[TELEPORT ERROR] " + errorMessage);

        }

    }

    public void logSaveInventory(Player player) {
        String name = player.getName();

        File dataDir = new File(plugin.getDataFolder(), "inventories");
        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }

        File dataFile = new File(dataDir, name + ".yml");

        FileConfiguration data = YamlConfiguration.loadConfiguration(dataFile);

        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
        boolean isEnabled = plugin.getConfig().getBoolean("use-moscow-format", true);
        if (isEnabled) {
            ZonedDateTime nowMSK = ZonedDateTime.now(ZoneId.of("Europe/Moscow"));
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
            time = nowMSK.format(formatter);
        }

        String base64 = InventorySerializer.itemStackArrayToBase64(player.getInventory().getContents());

        data.set("inventory." + time, base64);

        try {
            data.save(dataFile);
        } catch (IOException e) {
            String errorFormat = plugin.getMessages().getString("error-save-inventory", "[INVENTORY ERROR] {player} {error}");
            String errorMessage = errorFormat.replace("{player}", name).replace("{error}", e.getMessage());
            plugin.getLogger().severe("[INVENTORY ERROR] " + errorMessage);
        }
    }

}
