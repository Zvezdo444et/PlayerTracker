# 📊 PlayerTracker

🌍 [English](README.md) | **Русский**

[![Paper/Spigot](https://img.shields.io/badge/Paper%2FSpigot-1.16.5-blue)](https://papermc.io)
[![Java](https://img.shields.io/badge/Java-16-orange)](https://www.oracle.com/java/)
[![Maven](https://img.shields.io/badge/Build-Maven-red)](https://maven.apache.org/)

Плагин для Paper/Spigot, который отслеживает статистику и действия игроков: заходы, выходы, команды, телепорты, историю инвентарей, убийства, смерти, блоки, крафт и многое другое — с базой данных и поддержкой PlaceholderAPI.

---

## 🚀 Особенности

- **Статистика игроков:** PvP-убийства/смерти, убийства мобов, сломанные/поставленные блоки, крафт, использованные/подобранные предметы, съеденная еда, горшки, стойки для брони, вспаханные грядки, тропинки, посаженные растения, выпитые зелья, сломанные предметы (с зачарованиями) и время в игре.
- **Логи действий:** заходы, выходы (с IP), команды и телепорты в отдельные файлы логов игроков, опционально в московском формате времени.
- **История инвентарей:** снимки инвентарей игроков с просмотром в GUI (`/invhist`).
- **PlaceholderAPI:** плейсхолдеры `%tracker_...%` для скорбордов, таб-листов и топов.
- **Хук экономики Vault:** плейсхолдер `%tracker_balance_any%`.
- **Хранилище:** по умолчанию SQLite; поддерживаются MySQL, MariaDB и PostgreSQL.
- **Полная настройка:** отслеживаемые блоки/мобы/предметы и переключатели статистики в `config.yml`; сообщения и форматы логов — в языковых файлах.
- **Языки:** тексты интерфейса на русском (`message.yml`) или английском (`message_en.yml`) — переключается ключом `language: ru|en` в `config.yml`.

---

## 🎮 Команды и права

| Команда | Описание | Право |
| :--- | :--- | :--- |
| `/tracker stats <игрок> <категория> [ключ\|all]` | Статистика игрока по категории | `playertracker.stats` |
| `/tracker reload` | Перезагрузка конфига и сообщений | `playertracker.admin` |
| `/invhist <никнейм>` | GUI истории инвентарей | `playertracker.invhist.moder` |

**Категории статистики:** `mobs`, `blocks`, `placed`, `crafts`, `used`, `picked`, `food`, `armorstand`, `pots`, `potions`, `broken_items`, `farmlands`, `grasspaths`, `planted` — плюс итоги (смерти, PvP-убийства, время в игре, баланс).

**Примеры плейсхолдеров:** `%tracker_balance_any%`, `%tracker_deaths_total%`, `%tracker_kills_total%`, `%tracker_time_total%`, `%tracker_mobs_all%`, `%tracker_mobs_ZOMBIE%`, `%tracker_blocks_DIAMOND_ORE%`, `%tracker_<категория>_<ключ|all>%`. Полный актуальный список — в файле `placeholders.txt` в папке данных плагина.

---

## ⚙️ Установка

1. Скачайте собранный `.jar` файл.
2. Поместите его в папку `/plugins/` вашего сервера.
3. Перезапустите сервер.
4. Настройте `config.yml` (хранилище, логи, отслеживаемые предметы) и языковой файл сообщений при необходимости.

## 🔨 Сборка из исходников

```bash
git clone https://github.com/Zvezdo444et/PlayerTracker.git
cd PlayerTracker
mvn package
```

Готовый jar плагина появится в папке `target/`.
