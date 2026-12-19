package ccx.plugin.anvilsmithing;

import ccx.plugin.Main;
import ccx.plugin.Util;
import com.google.common.base.Preconditions;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.*;
import org.bukkit.block.BlockState;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.WorldSaveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class AnvilGuiHandler implements Listener {//should only be instantiated once, for events
    public static final Map<BlockState, AnvilGui> INVENTORIES =new HashMap<>();
    protected static Material[] anvil_mats;
    protected static Material[] hammer_mats;
    public static void loadItems(FileConfiguration cfg){
        anvil_mats=cfg.getStringList("anvils.anvil_blocks").stream().map(Material::matchMaterial).toArray(Material[]::new);
        Preconditions.checkArgument(anvil_mats.length>0,"Couldn't load anvils.anvil_blocks from config.yaml");
        hammer_mats=cfg.getStringList("anvils.hammer_items").stream().map(Material::matchMaterial).toArray(Material[]::new);
        Preconditions.checkArgument(hammer_mats.length>0,"Couldn't load anvils.hammer_items from config.yaml");
        for(int i=0;i<8;i++){//buttons have defaults, anvils & hammers don't
            AnvilGui.CRAFT_BTNS[i]=cfg.getItemStack("anvils.button_items["+i+"]",Main.SERVER.getItemFactory().createItemStack("minecraft:lime_stained_glass_pane[minecraft:max_stack_size=1,minecraft:custom_name=\""+i+"\"]"));
        }
    }
    private static final @NotNull NamespacedKey ANVIL_COORDS_NSKEY=new NamespacedKey(Main.getPlugin(Main.class),"anvil_location");
    private static final @NotNull NamespacedKey ANVIL_INVENTORY_NSKEY=new NamespacedKey(Main.getPlugin(Main.class),"anvil_inventory");
    private static final @NotNull PersistentDataType<int[], int[]> ANVIL_COORDS_PERSISTENCE_TYPE=PersistentDataType.INTEGER_ARRAY;
    private static final @NotNull PersistentDataType<List<byte[]>,List<byte[]>> ANVIL_INVENTORY_PERSISTENCE_TYPE=PersistentDataType.LIST.byteArrays();
    @EventHandler
    public void onOpenAnvil(InventoryOpenEvent event){
        Location location = event.getInventory().getLocation();
        if((location==null)||!Util.anyStrictEqualFast(anvil_mats,location.getBlock().getBlockData().getMaterial())){return;}
        event.setCancelled(true);
        AnvilGui inv=INVENTORIES.computeIfAbsent(
                location.getBlock().getState(),
                (_)->new AnvilGui(location,null,null)
        );
        if(inv.user==null){
            inv.user=event.getPlayer().getUniqueId();
            if(Util.anyStrictEqualFast(hammer_mats,event.getPlayer().getInventory().getItemInMainHand().getType())){
                event.getPlayer().openInventory(inv.craftingInventory);
            }else {
                event.getPlayer().openInventory(inv.getInventory());
            }
        }else{
            event.getPlayer().sendActionBar(Component.text("This anvil is being used by "+inv.user).color(TextColor.color(Color.RED)));
        }
    }
    @EventHandler
    public void onCloseAnvil(InventoryCloseEvent event){
        if(!(event.getInventory().getHolder() instanceof AnvilGui inv)){return;}
        inv.user=null;
        inv.updateDisplayEntities();
        inv.updateCraftingInventory();
    }
    @EventHandler
    public void onGuiClick(InventoryClickEvent event){
        if((event.getInventory().getHolder() instanceof AnvilGui inv)){
            ItemStack i=event.getCurrentItem();
            if((i!=null)&& AnvilGui.immovable(i)){
                event.setCancelled(true);
            }
            if(event.getInventory()==inv.craftingInventory){
                byte btn=0;
                for(ItemStack j: AnvilGui.CRAFT_BTNS){
                    if(j.equals(i)){break;}
                    btn++;
                }
                if(btn<8){
                    inv.btn_seq.add(btn);
                    inv.checkCrafting();
                    return;
                }
                event.setCancelled(true);
            }else{
                inv.updateDisplayEntities();
            }
        }
    }
    @EventHandler
    public void onBreakBlock(BlockBreakEvent event){
        BlockState block=event.getBlock().getState();
        if(INVENTORIES.containsKey(block)){
            INVENTORIES.get(block).onBreak();
            INVENTORIES.get(block).cleanup();
        }
    }
    @EventHandler
    public void onBlockFall(BlockPhysicsEvent event){
        BlockState block=event.getBlock().getState();
        if(INVENTORIES.containsKey(block)){//only physics event for anvil is fall
            INVENTORIES.get(block).onBreak();
            INVENTORIES.get(block).cleanup();
        }
    }
    @EventHandler
    public void onLoadChunk(ChunkLoadEvent event){
        Chunk chunk=event.getChunk();
        PersistentDataContainer pdc=chunk.getPersistentDataContainer();
        int[] coords=pdc.get(ANVIL_COORDS_NSKEY,ANVIL_COORDS_PERSISTENCE_TYPE);
        List<byte[]> items=pdc.get(ANVIL_INVENTORY_NSKEY,ANVIL_INVENTORY_PERSISTENCE_TYPE);
        if((coords!=null)&&(items!=null)){
            for(int i=0;i<(coords.length/3);i++){
                int x=coords[3*i],y=coords[3*i+1],z=coords[3*i+2];//local to chunk
                if((x>15)||(z>15)||(x<0)||(y<0)){continue;}
                BlockState key=chunk.getBlock(x,y,z).getState();
                ItemStack[] stacks=ItemStack.deserializeItemsFromBytes(items.get(i));
                for(Material j:anvil_mats){if(j==key.getType()) {
                    INVENTORIES.put(key, new AnvilGui(
                        key.getLocation(),
                            stacks[0],
                            stacks[1]
                    ));
                    break;
                }}
            }
        }
    }
    @EventHandler
    public void onWorldSave(WorldSaveEvent event){
        World w=event.getWorld();
        HashMap<Chunk,ArrayList<byte[]>> items=new HashMap<>();
        HashMap<Chunk,ArrayList<int[]>> locations=new HashMap<>();
        INVENTORIES.forEach((k,v)->{
            if(k.getWorld()!=w){return;}
            Chunk c=w.getChunkAt(k.getLocation());
            locations.computeIfAbsent(c,(_)->new ArrayList<>()).add(new int[]{(k.getX()%16+16)%16,k.getY(),(k.getZ()%16+16)%16});
            items.computeIfAbsent(c,(_)->new ArrayList<>()).add(ItemStack.serializeItemsAsBytes(new ItemStack[]{v.getLeftItem(),v.getRightItem()}));
        });
        Main.LOG.info("Saving for all locations: "+locations+"("+locations.size()+")");
        locations.forEach((k,v)->{
            Main.LOG.info("Saving anvils for "+k.getX()+","+k.getZ());
            int[] v1=new int[v.size()*3];
            for(int i=0;i<v.size();i++){
                int[] v2=v.get(i);
                v1[i*3]=v2[0];v1[i*3+1]=v2[1];v1[i*3+2]=v2[2];
            }
            k.getPersistentDataContainer().set(ANVIL_COORDS_NSKEY,ANVIL_COORDS_PERSISTENCE_TYPE,v1);
            List<byte[]> l=items.get(k);
            Main.LOG.info("Saved "+l.size()+" anvils");
            k.getPersistentDataContainer().set(ANVIL_INVENTORY_NSKEY,ANVIL_INVENTORY_PERSISTENCE_TYPE,l);
        });
    }
}
