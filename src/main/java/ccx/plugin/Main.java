package ccx.plugin;
import ccx.plugin.anvilsmithing.AnvilCraftingRecipes;
import ccx.plugin.anvilsmithing.AnvilGuiHandler;
import ccx.plugin.knapping.KnappingGuiHandler;
import ccx.plugin.skills.SkillTree;
import io.papermc.paper.threadedregions.scheduler.RegionScheduler;
import org.bukkit.Server;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventException;
import org.bukkit.event.world.WorldSaveEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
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
    private FileConfiguration getExtraConfig(String name){
        YamlConfiguration out=YamlConfiguration.loadConfiguration(new File(getDataFolder(),name));
        InputStream defaults = getResource(name);
        assert defaults!=null;
        out.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(defaults,StandardCharsets.UTF_8)));
        return out;
    }
    @Override
    public void onEnable(){
        PluginManager mng=getServer().getPluginManager();
        mng.registerEvents(new AnvilGuiHandler(),this);
        mng.registerEvents(new KnappingGuiHandler(),this);
        FileConfiguration cfg=getConfig();
        Util.loadItems(cfg);
        AnvilGuiHandler.loadItems(cfg);
        AnvilCraftingRecipes.loadRecipes(cfg);
        KnappingGuiHandler.loadRecipes(cfg);
        SkillTree.registerSkills(getExtraConfig("skills.yml"));
    }
    @Override
    public void onDisable(){
        getServer().getWorlds().forEach((w)-> {
            w.save();
            WorldSaveEvent e=new WorldSaveEvent(w);//a poor man's manual save
            for (RegisteredListener i:WorldSaveEvent.getHandlerList().getRegisteredListeners()){
                if(i.getPlugin()!=this){return;}
                try {
                    i.callEvent(e);
                } catch (EventException ex) {
                    throw new RuntimeException("Couldn't save world "+w,ex);
                }
            }
        });
    }
}
