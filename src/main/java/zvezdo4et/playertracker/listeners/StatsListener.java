package zvezdo4et.playertracker.listeners;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import zvezdo4et.playertracker.PlayerTracker;
import zvezdo4et.playertracker.models.PlayerStats;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class StatsListener implements Listener {

    private final PlayerTracker plugin;

    public StatsListener(PlayerTracker plugin) {
        this.plugin = plugin;
    }


    @EventHandler
    public void onPlayerJoinStats(PlayerJoinEvent e) {
        if (plugin.getConfig().getBoolean("enable-stats", true)) {
            plugin.getStatsManager().loadPlayer(e.getPlayer().getName());
        }
    }

    @EventHandler
    public void onPlayerQuitStats(PlayerQuitEvent e) {
        if (plugin.getConfig().getBoolean("enable-stats", true)) {
            plugin.getStatsManager().savePlayer(e.getPlayer().getName(), true);
        }
    }


    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent e) {
        if (plugin.getConfig().getBoolean("enable-stats", true) && plugin.getConfig().getBoolean("enable-block-break-stats", true)) {
            Player player = e.getPlayer();
            String blockName = e.getBlock().getType().name();

            if (plugin.getStatsManager().isTrackedBlock(blockName)) {
                PlayerStats stats = plugin.getStatsManager().getStats(player.getName());

                if (stats != null) {
                    stats.addStat(stats.getBrokenBlocks(), blockName);
                }

            }

        }

    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent e) {
        if (plugin.getConfig().getBoolean("enable-stats", true) && plugin.getConfig().getBoolean("enable-death-stats", true)) {
            Player player = e.getEntity();
            PlayerStats stats = plugin.getStatsManager().getStats(player.getName());
            if (stats != null) {
                stats.addDeath();
            }
        }
        if (plugin.getConfig().getBoolean("enable-stats", true) && plugin.getConfig().getBoolean("enable-kill-stats", true)) {
            Player victim = e.getEntity();
            Player killer = victim.getKiller();
            if (killer != null && !killer.equals(victim)) {
                PlayerStats killerStats = plugin.getStatsManager().getStats(killer.getName());

                if (killerStats != null) {
                    long currentTime = System.currentTimeMillis();
                    long cooldownMs = plugin.getConfig().getLong("player-kill-cooldown", 0) * 1000;

                    long lastKillForThisVictim = killerStats.getLastKillTimestamp(victim.getName());

                    if (currentTime - lastKillForThisVictim < cooldownMs) {
                        return;
                    }

                    killerStats.addPlayerKill();
                    killerStats.setLastKillTimestamp(victim.getName(), currentTime);
                }
            }
        }
    }

    @EventHandler
    public void onMobDeath(org.bukkit.event.entity.EntityDeathEvent e) {
        if (plugin.getConfig().getBoolean("enable-stats", true) && plugin.getConfig().getBoolean("enable-mob-kill-stats", true)) {
            Player killer = e.getEntity().getKiller();

            if (killer != null) {
                String mobName = e.getEntityType().name();

                if (plugin.getStatsManager().isTrackedMob(mobName)) {
                    PlayerStats stats = plugin.getStatsManager().getStats(killer.getName());

                    if (stats != null) {
                        stats.addStat(stats.getKilledMobs(), mobName);
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerCraft(CraftItemEvent e) {
        if (!plugin.getConfig().getBoolean("enable-stats", true) ||
                !plugin.getConfig().getBoolean("enable-craft-item-stats", true)) return;

        Player player = (Player) e.getWhoClicked();
        ItemStack result = e.getRecipe().getResult();
        String itemName = result.getType().name();

        if (!plugin.getStatsManager().isTrackedItem(itemName)) return;

        ClickType click = e.getClick();
        int amount = 0;

        if (click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT) {
            int created = getMaxCraftAmount(e);
            int fit = getCanFitAmount(player, result);
            amount = Math.min(created, fit);
        }

        else if (click == ClickType.DROP || click == ClickType.CONTROL_DROP) {
            amount = result.getAmount();
        }

        else if (click == ClickType.NUMBER_KEY) {
            int hotbarSlot = e.getHotbarButton();
            ItemStack hotbarItem = player.getInventory().getItem(hotbarSlot);
            int resultAmount = result.getAmount();

            if (hotbarItem == null || hotbarItem.getType() == Material.AIR) {
                amount = resultAmount;
            }
            else if (hotbarItem.isSimilar(result)) {
                amount = 0;
            }
            else {
                amount = 0;
            }
        }

        else if (click.isLeftClick() || click.isRightClick()) {
            ItemStack cursor = e.getCursor();
            if (cursor.getType() == Material.AIR ||
                    (cursor.isSimilar(result) && cursor.getAmount() + result.getAmount() <= cursor.getMaxStackSize())) {
                amount = result.getAmount();
            }
        }

        if (amount > 0) {
            addCraftStat(player, itemName, amount);
        }
    }

    private void addCraftStat(Player player, String itemName, int amount) {
        PlayerStats stats = plugin.getStatsManager().getStats(player.getName());
        if (stats != null) {
            Map<String, Integer> crafts = stats.getCraftedItems();
            crafts.put(itemName, crafts.getOrDefault(itemName, 0) + amount);
        }
    }

    private int getMaxCraftAmount(CraftItemEvent e) {
        int minItems = Integer.MAX_VALUE;
        boolean hasItems = false;
        for (ItemStack item : e.getInventory().getMatrix()) {
            if (item != null && item.getType() != Material.AIR) {
                minItems = Math.min(minItems, item.getAmount());
                hasItems = true;
            }
        }
        if (!hasItems) return 0;
        return minItems * e.getRecipe().getResult().getAmount();
    }

    private int getCanFitAmount(Player p, ItemStack item) {
        int count = 0;
        for (ItemStack i : p.getInventory().getStorageContents()) {
            if (i == null || i.getType() == Material.AIR) {
                count += item.getMaxStackSize();
            } else if (i.isSimilar(item)) {
                count += Math.max(0, i.getMaxStackSize() - i.getAmount());
            }
        }
        return count;
    }

    @EventHandler
    public void PlayerItemBreakEvent(PlayerItemBreakEvent e) {
        if (plugin.getConfig().getBoolean("enable-stats", true)) {
            if (!plugin.getConfig().getBoolean("enable-item-break-stats", true)) return;
            ItemStack item = e.getBrokenItem();
            String material = item.getType().name();

            List<String> enchantList = new ArrayList<>();
            item.getEnchantments().forEach((enchant, level) -> {
                enchantList.add(enchant.getKey().getKey().toUpperCase() + ":" + level);
            });
            java.util.Collections.sort(enchantList);

            String enchants = enchantList.isEmpty() ? "NONE" : String.join(",", enchantList);

            PlayerStats stats = plugin.getStatsManager().getStats(e.getPlayer().getName());
            if (stats != null) {
                stats.addBrokenItem(material, enchants);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDropItem(PlayerDropItemEvent e) {
        if (plugin.getConfig().getBoolean("enable-stats", true) && plugin.getConfig().getBoolean("enable-pickup-item-stats", true)) {
            e.getItemDrop().setMetadata("dropped_by_player",
                    new FixedMetadataValue(plugin, true));
        }
    }

    @EventHandler
    public void PlayerItemPickUpEvent(EntityPickupItemEvent e) {
        if (plugin.getConfig().getBoolean("enable-stats", true) && plugin.getConfig().getBoolean("enable-pickup-item-stats", true)) {

            if (!(e.getEntity() instanceof Player player)) return;

            if (e.getItem().hasMetadata("dropped_by_player")) {
                return;
            }

            String materialName = e.getItem().getItemStack().getType().name();
            int amount = e.getItem().getItemStack().getAmount();

            if (plugin.getStatsManager().isTrackedPicked(materialName)) {

                PlayerStats stats = plugin.getStatsManager().getStats(player.getName());

                if (stats != null) {
                    Map<String, Integer> pickedMap = stats.getPickedUpItems();
                    pickedMap.put(materialName, pickedMap.getOrDefault(materialName, 0) + amount);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerUseItem(PlayerInteractEvent e) {
        if (plugin.getConfig().getBoolean("enable-stats", true) && plugin.getConfig().getBoolean("enable-used-item-stats", true)) {

            Player player = e.getPlayer();
            ItemStack item = e.getItem();
            if (item == null) return;

            String mat = item.getType().name();

            if (e.getAction().name().contains("RIGHT_CLICK")) {

                if (e.getClickedBlock() != null) {
                    Material clickedMat = e.getClickedBlock().getType();

                    if (clickedMat == Material.RESPAWN_ANCHOR && mat.equals("GLOWSTONE")) {
                        incrementUsed(player, "GLOWSTONE");
                        return;
                    }

                    if (clickedMat == Material.LODESTONE && mat.equals("COMPASS")) {
                        if (item.getItemMeta() instanceof org.bukkit.inventory.meta.CompassMeta meta) {
                            if (!meta.hasLodestone()) {
                                incrementUsed(player, "COMPASS");
                                return;
                            } else {
                                return;
                            }
                        }
                    }

                    if (clickedMat == Material.BELL) {
                        incrementUsed(player, "BELL");
                        return;
                    }

                    if ((clickedMat == Material.CAMPFIRE || clickedMat == Material.SOUL_CAMPFIRE) && (mat.equals("FLINT_AND_STEEL") || mat.equals("FIRE_CHARGE"))) {
                        if (e.getClickedBlock().getBlockData() instanceof org.bukkit.block.data.type.Campfire campfire) {
                            if (!campfire.isLit()) {
                                incrementUsed(player, "CAMPFIRE_ON");
                            }
                        }
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityInteract(PlayerInteractEntityEvent e) {
        if (plugin.getConfig().getBoolean("enable-stats", true) && plugin.getConfig().getBoolean("enable-used-item-stats", true)) {

            Player player = e.getPlayer();
            ItemStack item = player.getInventory().getItem(e.getHand());
            if (item == null) return;

            String mat = item.getType().name();

            if (mat.equals("NAME_TAG")) {
                incrementUsed(player, "NAME_TAG");
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCrystalExplode(org.bukkit.event.entity.EntityDamageByEntityEvent e) {
        if (plugin.getConfig().getBoolean("enable-stats", true) && plugin.getConfig().getBoolean("enable-used-item-stats", true)) {
            if (e.getEntityType() == org.bukkit.entity.EntityType.ENDER_CRYSTAL) {
                if (e.getDamager() instanceof Player player) {
                    incrementUsed(player, "END_CRYSTAL");
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExperienceBottleThrow(org.bukkit.event.entity.ProjectileLaunchEvent e) {
        if (plugin.getConfig().getBoolean("enable-stats", true) && plugin.getConfig().getBoolean("enable-used-item-stats", true)) {
            if (e.getEntity() instanceof org.bukkit.entity.ThrownExpBottle bottle) {
                if (bottle.getShooter() instanceof Player player) {
                    if (plugin.getConfig().getBoolean("enable-stats", true) &&
                            plugin.getConfig().getBoolean("enable-used-item-stats", true)) {

                        incrementUsed(player, "EXPERIENCE_BOTTLE");
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCampfireExtinguish(PlayerInteractEvent e) {
        if (plugin.getConfig().getBoolean("enable-stats", true) && plugin.getConfig().getBoolean("enable-used-item-stats", true)) {
            if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
            if (e.getClickedBlock() == null) return;

            Block block = e.getClickedBlock();
            if (block.getType() == Material.CAMPFIRE || block.getType() == Material.SOUL_CAMPFIRE) {
                org.bukkit.block.data.type.Campfire campfire = (org.bukkit.block.data.type.Campfire) block.getBlockData();

                if (campfire.isLit()) {
                    ItemStack item = e.getItem();
                    if (item != null && item.getType().name().contains("_SHOVEL")) {
                        incrementUsed(e.getPlayer(), "EXTINGUISHED_CAMPFIRE");
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent e) {
        if (!plugin.getConfig().getBoolean("enable-stats", true)) return;
        if (plugin.getConfig().getBoolean("enable-used-item-stats", true)) {
            Material placedMat = e.getBlockPlaced().getType();
            // В Minecraft зажигание блока — это установка блока FIRE или SOUL_FIRE
            if (placedMat == Material.FIRE || placedMat == Material.SOUL_FIRE) {
                ItemStack item = e.getItemInHand();
                if (item.getType() == Material.FLINT_AND_STEEL) {
                    incrementUsed(e.getPlayer(), "FLINT_AND_STEEL");
                }
                if (item.getType() == Material.FIRE_CHARGE) {
                    incrementUsed(e.getPlayer(), "FIRE_CHARGE");
                }
            }
        }
        if (plugin.getConfig().getBoolean("enable-block-place-stats", true)) {
            Player player = e.getPlayer();
            String blockName = e.getBlock().getType().name();

            if (plugin.getStatsManager().isTrackedBlockPlace(blockName)) {
                PlayerStats stats = plugin.getStatsManager().getStats(player.getName());

                if (stats != null) {
                    stats.addStat(stats.getBrokenBlocks(), blockName);
                }

            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlaceInPot(PlayerInteractEvent e) {
        if (!plugin.getConfig().getBoolean("enable-stats", true)) return;
        if (!plugin.getConfig().getBoolean("enable-used-item-stats", true)) return;
        if (!plugin.getStatsManager().isTrackedUsed("POT")) return;
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Block block = e.getClickedBlock();
        if (block == null || block.getType() != Material.FLOWER_POT) return;

        if (e.getPlayer().isSneaking()) return;

        ItemStack item = e.getItem();
        if (item == null || item.getType() == Material.AIR) return;

        if (!isPottable(item.getType())) return;

        if (block.getType() == Material.FLOWER_POT) {
            String itemName = item.getType().name();
            incrementStat(e.getPlayer(), "pots", itemName);
        }
    }

    private boolean isPottable(Material mat) {
        String name = mat.name();
        return name.endsWith("_SAPLING") || name.endsWith("_TULIP") ||
                name.endsWith("_MUSHROOM") || name.endsWith("_FERN") ||
                mat == Material.DANDELION || mat == Material.POPPY ||
                mat == Material.BLUE_ORCHID || mat == Material.ALLIUM ||
                mat == Material.AZURE_BLUET || mat == Material.OXEYE_DAISY ||
                mat == Material.CORNFLOWER || mat == Material.LILY_OF_THE_VALLEY ||
                mat == Material.WITHER_ROSE || mat == Material.CACTUS ||
                mat == Material.BAMBOO;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onArmorStandInteract(PlayerInteractAtEntityEvent e) {
        if (!plugin.getConfig().getBoolean("enable-stats", true) ||
                !plugin.getConfig().getBoolean("enable-used-item-stats", true) ||
                !plugin.getStatsManager().isTrackedUsed("ARMOR_STAND")) return;

        if (!(e.getRightClicked() instanceof org.bukkit.entity.ArmorStand armorStand)) return;

        Player player = e.getPlayer();
        ItemStack itemInHand = player.getInventory().getItem(e.getHand());

        if (itemInHand == null || itemInHand.getType() == Material.AIR) return;

        Material mat = itemInHand.getType();
        String matName = mat.name();

        if (isWearable(mat)) {
            incrementStat(player, "armorstand", matName);
        }
    }

    private boolean isWearable(Material mat) {
        String name = mat.name();
        return name.contains("HELMET") ||
                name.contains("CHESTPLATE") ||
                name.contains("LEGGINGS") ||
                name.contains("BOOTS") ||
                name.contains("SKULL") ||
                name.contains("HEAD") ||
                mat == Material.PUMPKIN ||
                mat == Material.ELYTRA;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent e) {
        if (!plugin.getConfig().getBoolean("enable-stats", true)) return;
        if (!plugin.getConfig().getBoolean("enable-used-item-stats", true)) return;
        if (!plugin.getStatsManager().isTrackedUsed("FOOD")) return;
        ItemStack item = e.getItem();
        Material mat = item.getType();

        if (mat == Material.POTION || mat == Material.SPLASH_POTION || mat == Material.LINGERING_POTION) {
            return;
        } else {
            incrementStat(e.getPlayer(), "food", mat.name());
        }
    }

    private void incrementStat(Player player, String type, String key) {
        PlayerStats stats = plugin.getStatsManager().getStats(player.getName());
        if (stats != null) {
            Map<String, Integer> map = stats.getSessionMap(type);
            map.put(key, map.getOrDefault(key, 0) + 1);
        }
    }

    private void incrementUsed(Player player, String materialName) {
        if (plugin.getStatsManager().isTrackedUsed(materialName)) {
            PlayerStats stats = plugin.getStatsManager().getStats(player.getName());
            if (stats != null) {
                stats.addStat(stats.getUsedItems(), materialName);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPotionConsume(PlayerItemConsumeEvent e) {
        if (!plugin.getConfig().getBoolean("enable-stats", true)) return;
        if (!plugin.getConfig().getBoolean("enable-potion-use-stats", true)) return;
        ItemStack item = e.getItem();
        if (item.getType() == Material.POTION) {
            processPotionUse(e.getPlayer(), item);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPotionThrow(ProjectileLaunchEvent e) {
        if (!plugin.getConfig().getBoolean("enable-stats", true)) return;
        if (!plugin.getConfig().getBoolean("enable-potion-use-stats", true)) return;
        if (e.getEntity() instanceof org.bukkit.entity.ThrownPotion potion) {
            if (potion.getShooter() instanceof Player player) {
                processPotionUse(player, potion.getItem());
            }
        }
    }

    private void processPotionUse(Player player, ItemStack item) {
        PlayerStats stats = plugin.getStatsManager().getStats(player.getName());
        if (stats == null) return;

        String itemType = item.getType().name();
        List<String> effectList = new ArrayList<>();

        if (item.getItemMeta() instanceof org.bukkit.inventory.meta.PotionMeta meta) {

            if (meta.getBasePotionData() != null && meta.getBasePotionData().getType() != null) {
                effectList.add(meta.getBasePotionData().getType().name());
            }

            if (meta.hasCustomEffects()) {
                meta.getCustomEffects().forEach(eff -> {
                    effectList.add(eff.getType().getName() + ":" + (eff.getAmplifier() + 1));
                });
            }
        }

        java.util.Collections.sort(effectList);
        String effects = effectList.isEmpty() ? "WATER_OR_EMPTY" : String.join(",", effectList);

        stats.addPotionStat(itemType, effects);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTillingAndPathing(PlayerInteractEvent e) {
        if (!plugin.getConfig().getBoolean("enable-stats", true)) return;
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Block block = e.getClickedBlock();
        if (block == null) return;

        if (e.getPlayer().isSneaking() && e.hasItem()) {
            if (e.getItem().getType().isBlock()) return;
        }

        Player player = e.getPlayer();
        ItemStack item = e.getItem();
        if (item == null) return;

        final Material tool = item.getType();
        final Material target = block.getType();
        PlayerStats stats = plugin.getStatsManager().getStats(player.getName());
        if (stats == null) return;
        org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> {
            Material newType = block.getType();
            Block aboveBlock = block.getRelative(org.bukkit.block.BlockFace.UP);
            if (tool.name().endsWith("_HOE") && plugin.getConfig().getBoolean("enable-plow-stats", true)) {
                if (newType == Material.FARMLAND && target != Material.FARMLAND) {
                    stats.addStat(stats.getFarmlands(), "TOTAL_TILLED");
                }
            } else if (tool.name().endsWith("_SHOVEL") && plugin.getConfig().getBoolean("enable-grass-path-stats", true)) {
                if (newType.name().contains("PATH") && !target.name().contains("PATH")) {
                    stats.addStat(stats.getGrassPaths(), "TOTAL_PATHS");
                }
            }

            if (isSeed(tool) && plugin.getConfig().getBoolean("enable-planted-stats", true)) {
                if (aboveBlock.getType() != Material.AIR && aboveBlock.getType().isBlock()) {
                    if (target == Material.FARMLAND || target == Material.SOUL_SAND) {
                        incrementStat(player, "planted", "SEEDS_PLANTED");
                    }
                }
            }
        });
    }

    private boolean isSeed(Material material) {
        String name = material.name();
        return name.contains("SEEDS") ||
                material == Material.POTATO ||
                material == Material.CARROT ||
                material == Material.NETHER_WART ||
                material == Material.PUMPKIN_SEEDS ||
                material == Material.MELON_SEEDS;
    }

}


