package ccx.plugin;
import ccx.plugin.anvilsmithing.AnvilCraftingRecipes;
import ccx.plugin.anvilsmithing.AnvilGuiHandler;
import ccx.plugin.knapping.KnappingGuiHandler;
import ccx.plugin.skills.PlayerSkill;
import ccx.plugin.skills.SkillTree;
import ccx.plugin.skills.commands.SkillCommands;
import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.papermc.paper.threadedregions.scheduler.RegionScheduler;
import org.bukkit.Server;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventException;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.WorldSaveEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.RegisteredListener;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class Main extends JavaPlugin implements Listener{
    public static Logger LOG;
    public static RegionScheduler SCHEDULER;
    public static Server SERVER;
    public static Plugin PLUGIN;
    public static FileConfiguration CONFIG,SKILLS_CONFIG;
    @Override
    public void onLoad(){
        LOG=this.getLogger();
        SERVER=this.getServer();
        SCHEDULER=SERVER.getRegionScheduler();
        PLUGIN=this;
    }
    private FileConfiguration getExtraConfig(@NotNull String name,@NotNull String backup){
        YamlConfiguration out=YamlConfiguration.loadConfiguration(new File(getDataFolder(),name));
        InputStream defaults = getResource(backup);
        assert defaults!=null;
        out.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(defaults,StandardCharsets.UTF_8)));
        return out;
    }
    @Override
    public void onEnable(){
        PluginManager mng=getServer().getPluginManager();
        mng.registerEvents(this,this);
        mng.registerEvents(new AnvilGuiHandler(),this);
        mng.registerEvents(new KnappingGuiHandler(),this);
        CONFIG=getConfig();
        FileConfiguration SKILLS_CONFIG=getExtraConfig("skills.yml","skills_default.yml");
        Util.loadItems(CONFIG);
        AnvilGuiHandler.loadItems(CONFIG);
        AnvilCraftingRecipes.loadRecipes(CONFIG);
        KnappingGuiHandler.loadRecipes(CONFIG);
        SkillTree.registerSkills(SKILLS_CONFIG);
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS,(e)->SkillCommands.registerCommands(SKILLS_CONFIG,e.registrar()));
    }
    public void savePlayerData(UUID player)throws IOException{
        Map<String,PlayerSkill> p=SkillTree.players.get(player);
        if(p==null){return;}
        File dir=new File(getDataFolder(),"players");dir.mkdir();
        File entry=new File(dir,player+".yml");
        FileWriter fw=new FileWriter(entry);
        Yaml yaml=new Yaml(new PlayerSkill.PlayerSkillRepresenter(),new DumperOptions());
        fw.write(yaml.dump(SkillTree.players.get(player).values().stream().toList()));
        fw.close();
        LOG.info("Saved player data for "+player+" at "+entry.toPath());
    }
    @SuppressWarnings("unchecked") public void loadPlayerData (Player player){
        File dataFolder=new File(getDataFolder(),"players");dataFolder.mkdir();
        File dataFile=new File(dataFolder,player.getUniqueId()+".yml");
        if(!dataFile.exists()){
            Main.LOG.info("No player data found for "+player.getName()+" (first join?)");
            return;
        }
        Yaml yaml=new Yaml(new PlayerSkill.PlayerSkillConstructor(player.getUniqueId()));
        try{
            Object s=yaml.load(new FileReader(dataFile));
            SkillTree.players.put(player.getUniqueId(),((List<PlayerSkill>)s).stream().collect(Collectors.toMap((PlayerSkill s1)->s1.skill.name,(v)->v)));
            LOG.info("Loaded player data for "+player.getName()+" from "+dataFile.toPath());
        }catch(FileNotFoundException _){/*never happens trust me*/}
    }
    @EventHandler public void onJoin(PlayerJoinEvent event){loadPlayerData(event.getPlayer());}
    @EventHandler public void onLeave(PlayerConnectionCloseEvent event){
        try{
            savePlayerData(event.getPlayerUniqueId());
        }catch(IOException e){
            throw new RuntimeException("Couldn't save player data for "+event.getPlayerName()+"!",e);
        }
    }
    @Override public void onDisable(){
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
