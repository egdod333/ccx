package ccx.plugin.knapping;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

public class KnappingGui implements InventoryHolder {
    private Inventory inventory;
    @Override public @NotNull Inventory getInventory(){return inventory;}

}
