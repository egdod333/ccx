package ccx.plugin.knapping;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.Recipe;

public class KnappingGuiHandler implements Listener{
    public static void loadRecipes(FileConfiguration cfg){

    }
    @EventHandler
    public static void onClick(InventoryClickEvent event){
        if(event.getInventory().getHolder() instanceof KnappingGui inv){
            //do something
        }
    }
}
