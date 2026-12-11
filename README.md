# 📊 PlayerTracker

🌍 **English** | [Русский](README.ru.md)

[![Paper/Spigot](https://img.shields.io/badge/Paper%2FSpigot-1.16.5-blue)](https://papermc.io)
[![Java](https://img.shields.io/badge/Java-16-orange)](https://www.oracle.com/java/)
[![Maven](https://img.shields.io/badge/Build-Maven-red)](https://maven.apache.org/)

A Paper/Spigot plugin that tracks player statistics and actions: joins, quits, commands, teleports, inventory history, kills, deaths, blocks, crafting and more — with a database backend and PlaceholderAPI support.

---

## 🚀 Features

- **Player statistics:** PvP kills/deaths, mob kills, blocks broken/placed, crafts, items used/picked up, food eaten, flower pots, armor stands, farmland tilled, grass paths, crops planted, potions drank, items broken (with enchantments) and playtime.
- **Action logs:** joins, quits (with IPs), commands, and teleports to per-player log files, optionally in Moscow time format.
- **Inventory history:** snapshots of player inventories browsed in a GUI (`/invhist`).
- **PlaceholderAPI expansion:** `%tracker_...%` placeholders for scoreboards, tab lists, and tops.
- **Vault economy hook:** `%tracker_balance_any%` placeholder.
- **Storage:** SQLite by default; MySQL, MariaDB, and PostgreSQL supported.
- **Fully configurable:** tracked blocks/mobs/items and stat toggles in `config.yml`; messages and log formats in message files.
- **Languages:** interface texts in Russian (`message.yml`) or English (`message_en.yml`) — switch with `language: ru|en` in `config.yml`.

---

## 🎮 Commands & permissions

| Command | Description | Permission |
| :--- | :--- | :--- |
| `/tracker stats <player> <category> [key\|all]` | Show player statistics for a category | `playertracker.stats` |
| `/tracker reload` | Reload config and messages | `playertracker.admin` |
| `/invhist <nickname>` | Inventory history GUI | `playertracker.invhist.moder` |

**Statistic categories:** `mobs`, `blocks`, `placed`, `crafts`, `used`, `picked`, `food`, `armorstand`, `pots`, `potions`, `broken_items`, `farmlands`, `grasspaths`, `planted` — plus totals (deaths, PvP kills, playtime, balance).

**Placeholder examples:** `%tracker_balance_any%`, `%tracker_deaths_total%`, `%tracker_kills_total%`, `%tracker_time_total%`, `%tracker_mobs_all%`, `%tracker_mobs_ZOMBIE%`, `%tracker_blocks_DIAMOND_ORE%`, `%tracker_<category>_<key|all>%`. Full up-to-date list: `placeholders.txt` in the plugin data folder.

---

## ⚙️ Installation

1. Download the compiled `.jar` file.
2. Place it in the `/plugins/` folder of your server.
3. Restart the server.
4. Configure `config.yml` (storage, logs, tracked items) and the message file for your language if needed.

## 🔨 Building from source

```bash
git clone https://github.com/Zvezdo444et/PlayerTracker.git
cd PlayerTracker
mvn package
```

The finished plugin jar will be in the `target/` folder.
