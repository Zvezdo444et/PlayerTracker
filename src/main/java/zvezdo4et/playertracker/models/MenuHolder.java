package zvezdo4et.playertracker.models;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

public class MenuHolder implements InventoryHolder {

    int menuId;
    String targetName;
    int page;
    public MenuHolder(int menuId, String targetName, int page) {
        this.menuId = menuId;
        this.targetName = targetName;
        this.page = page;
    }
    public MenuHolder(int menuId) {
        this(menuId, null, 0);
    }

    public int getMenuId() { return menuId; }
    public String getTargetName() { return targetName; }
    public int getPage() { return page; }

    @Override
    public @NotNull Inventory getInventory() {
        return null;
    }

}
