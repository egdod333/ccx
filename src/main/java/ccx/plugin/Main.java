package ccx.plugin;
import ccx.plugin.anvilsmithing.AnvilCraftingRecipes;
import ccx.plugin.anvilsmithing.AnvilGui;
import ccx.plugin.anvilsmithing.AnvilGuiHandler;
import io.papermc.paper.threadedregions.scheduler.RegionScheduler;
import org.bukkit.Server;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Logger;

public class Main extends JavaPlugin {
    public static Logger LOG;
    public static RegionScheduler SCHEDULER;
    public static Server SERVER;
    public static Plugin PLUGIN;
    @Override
    public void onLoad(){
        LOG=this.getLogger();
        SERVER=this.getServer();
        SCHEDULER=SERVER.getRegionScheduler();
        PLUGIN=this;
    }
    @Override
    public void onEnable(){
        Server server=getServer();
        server.getPluginManager().registerEvents(new AnvilGuiHandler(),this);
        FileConfiguration cfg=getConfig();
        AnvilGuiHandler.loadItemsFromConfig(cfg);
        AnvilCraftingRecipes.loadRecipes(cfg);
        AnvilGuiHandler.loadAnvilInventories(this);
    }
    @Override
    public void onDisable(){
        AnvilGuiHandler.saveAnvilInventories(SERVER.getWorlds());
    }
}
