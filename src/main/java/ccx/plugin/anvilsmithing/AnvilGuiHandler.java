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
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class AnvilGuiHandler implements Listener {//should only be instantiated once, for events
    public static final Map<BlockState, AnvilGui.AnvilInventoryCustom> INVENTORIES =new HashMap<>();
    protected static Material[] anvil_mats;
    protected static Material[] hammer_mats;
    public static void loadItemsFromConfig(FileConfiguration cfg){
        anvil_mats=cfg.getStringList("anvils.anvil_blocks").stream().map(Material::matchMaterial).toArray(Material[]::new);
        Preconditions.checkArgument(anvil_mats.length>0,"Couldn't load anvils.anvil_blocks from config.yaml");

        hammer_mats=cfg.getStringList("anvils.hammer_items").stream().map(Material::matchMaterial).toArray(Material[]::new);
        Preconditions.checkArgument(hammer_mats.length>0,"Couldn't load anvils.hammer_items from config.yaml");
        AnvilGui.AnvilInventoryCustom.BACKGROUND_ITEM=cfg.getItemStack("anvils.background_item", Main.SERVER.getItemFactory().createItemStack("minecraft:light_gray_stained_glass_pane[minecraft:max_stack_size=1,minecraft:custom_name=\"\"]"));
        AnvilGui.AnvilInventoryCustom.INVALID_ITEM   =cfg.getItemStack("anvils.invalid_item",   Main.SERVER.getItemFactory().createItemStack("minecraft:barrier[minecraft:max_stack_size=1,minecraft:custom_name=\"\"]"));
        for (int i=0;i<8;i++){
            AnvilGui.AnvilInventoryCustom.CRAFT_BTNS[i]=cfg.getItemStack("anvils.button_items["+i+"]",Main.SERVER.getItemFactory().createItemStack("minecraft:lime_stained_glass_pane[minecraft:max_stack_size=1,minecraft:custom_name=\""+i+"\"]"));
        }
    }
    private static final @NotNull NamespacedKey ANVIL_COORDS_NSKEY=new NamespacedKey(Main.getPlugin(Main.class),"anvil_location");
    private static final @NotNull NamespacedKey ANVIL_INVENTORY_NSKEY=new NamespacedKey(Main.getPlugin(Main.class),"anvil_inventory");
    private static final @NotNull PersistentDataType<int[], int[]> ANVIL_COORDS_PERSISTENCE_TYPE=PersistentDataType.INTEGER_ARRAY;
    private static final @NotNull PersistentDataType<List<List<byte[]>>, List<List<byte[]>>> ANVIL_INVENTORY_PERSISTENCE_TYPE=PersistentDataType.LIST.listTypeFrom(PersistentDataType.LIST.byteArrays());
    public static void saveAnvilInventories(List<World> worlds){
        for(World world:worlds) {
            Main.LOG.info("Saving anvil data for "+world.getName());
            ArrayList<List<byte[]>> l = new ArrayList<>();
            ArrayList<Integer> coords = new ArrayList<>();
            INVENTORIES.forEach((k, v) -> {
                if (k.getWorld() != (world)) {
                    return;
                }
                ArrayList<byte[]> l1 = new ArrayList<>();
                ItemStack lItem=v.getLeftItem();
                if((lItem!=null)&&(!lItem.isEmpty())){l1.add(lItem.serializeAsBytes());}/*can't add null so we just don't and if */
                ItemStack rItem=v.getRightItem();
                if((rItem!=null)&&(!rItem.isEmpty())){l1.add(rItem.serializeAsBytes());}/*there's a right item with no left it goes to left on server restart*/
                l.add(l1);//not really a big deal i don't care
                coords.add(k.getX());
                coords.add(k.getY());
                coords.add(k.getZ());
            });
            PersistentDataContainer pdc=world.getPersistentDataContainer();
            pdc.set(ANVIL_INVENTORY_NSKEY,
                    ANVIL_INVENTORY_PERSISTENCE_TYPE,
                    l
            );
            pdc.set(ANVIL_COORDS_NSKEY,
                    ANVIL_COORDS_PERSISTENCE_TYPE,
                    Arrays.stream(coords.toArray()).mapToInt(i -> (int) i).toArray()//list<integer>->int[]
            );
        }
    }
    public static void loadAnvilInventories(Plugin plugin){
        List<World> worlds=Main.SERVER.getWorlds();
        for(World world:worlds){
            Main.LOG.info("Loading anvil data for "+world.getName());
            List<List<byte[]>> lists=world.getPersistentDataContainer().get(ANVIL_INVENTORY_NSKEY,ANVIL_INVENTORY_PERSISTENCE_TYPE);
            int[] coords=world.getPersistentDataContainer().get(ANVIL_COORDS_NSKEY,ANVIL_COORDS_PERSISTENCE_TYPE);
            if((lists!=null)&&(coords!=null)){
                int i=0;
                for(List<byte[]> items:lists){
                    if((3*i+2)>=coords.length){break;}
                    int x=coords[3*i],y=coords[3*i+1],z=coords[3*i+2];
                    Location loc=new Location(world,x,y,z);
                    Main.SERVER.getRegionScheduler().execute(plugin,loc,()->{
                        BlockState key=world.getBlockState(x,y,z);
                        for(Material j:anvil_mats){if(j==key.getType()){
                            INVENTORIES.put(key,new AnvilGui.AnvilInventoryCustom(loc,
                                    (!items.isEmpty())?ItemStack.deserializeBytes(items.get(0)):ItemStack.of(Material.AIR),
                                    (items.size()>1)  ?ItemStack.deserializeBytes(items.get(1)):ItemStack.of(Material.AIR)));
                            return;
                        }}
                        Main.LOG.warning("Found anvil data for a non-anvil block at "+key.getLocation()+" ("+key.getType()+"), discarding");
                    });
                    i++;
                }
            }
        }
//        ItemStack.deserializeBytes()
    }
    @EventHandler
    public void onOpenAnvil(InventoryOpenEvent event){
        Location location = event.getInventory().getLocation();
        if((location==null)||!Util.anyStrictEqualFast(anvil_mats,location.getBlock().getBlockData().getMaterial())){return;}
        event.setCancelled(true);
        AnvilGui.AnvilInventoryCustom inv=INVENTORIES.computeIfAbsent(
                location.getBlock().getState(),
                (_)->new AnvilGui.AnvilInventoryCustom(location,null,null)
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
        if(!(event.getInventory().getHolder() instanceof AnvilGui.AnvilInventoryCustom inv)){return;}
        inv.user=null;
        inv.updateDisplayEntities();
        inv.updateCraftingInventory();
    }
    @EventHandler
    public void onGuiClick(InventoryClickEvent event){
        if((event.getInventory().getHolder() instanceof AnvilGui.AnvilInventoryCustom inv)){
            ItemStack i=event.getCurrentItem();
            if((i!=null)&& AnvilGui.AnvilInventoryCustom.immovable(i)){
                event.setCancelled(true);
            }
            if(event.getInventory()==inv.craftingInventory){
                byte btn=0;
                for(ItemStack j: AnvilGui.AnvilInventoryCustom.CRAFT_BTNS){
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
}
