package ccx.plugin.knapping;

import ccx.plugin.Main;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.*;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class KnappingGui implements InventoryHolder{
    private @NotNull Inventory inventory;
    @Override public @NotNull Inventory getInventory(){return inventory;}
    public KnappingGui(@NonNull KnappingRecipeGroup recipe){
        if((recipe.height<=3)&&(recipe.width<=3)){
            inventory=Main.SERVER.createInventory(this,InventoryType.WORKBENCH);
        }else if((recipe.height<=4)&&(recipe.width<=5)){
            inventory=Main.SERVER.createInventory(this,9*(recipe.height+2));
        }else{
            throw new IllegalArgumentException("Knapping recipe is too big! We can only fit 5x4 in a chest inventory, requested "+recipe.width+"x"+recipe.height+"!");
        }
    }
}