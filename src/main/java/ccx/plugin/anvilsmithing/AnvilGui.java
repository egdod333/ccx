package ccx.plugin.anvilsmithing;

import ccx.plugin.Main;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.*;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import org.jspecify.annotations.NonNull;

import java.util.*;

import static java.lang.Math.PI;

public class AnvilGui implements Listener {
    public static class AnvilInventoryCustom implements InventoryHolder {
        private static final ItemStack PLACEHOLDER_ITEM=ItemStack.of(Material.LIGHT_GRAY_STAINED_GLASS_PANE);
        public UUID user=null;
        public Location location;
        public ItemDisplay leftDisplay=null,rightDisplay=null;
        static{
            PLACEHOLDER_ITEM.editMeta((m)->{
                m.customName(Component.empty());
                m.setMaxStackSize(1);
            });
        }
        private final Inventory inventory;
        public AnvilInventoryCustom(Location loc,ItemStack left,ItemStack right){
            location=loc;
            inventory=Main.SERVER.createInventory(this,9,Component.text("Anvil"));
            inventory.setStorageContents(new ItemStack[]{
                PLACEHOLDER_ITEM.clone(),PLACEHOLDER_ITEM.clone(),PLACEHOLDER_ITEM.clone(),
                (left==null)?ItemStack.of(Material.AIR):left,PLACEHOLDER_ITEM.clone(),(right==null)?ItemStack.of(Material.AIR):right,
                PLACEHOLDER_ITEM.clone(),PLACEHOLDER_ITEM.clone(),PLACEHOLDER_ITEM.clone()});
//            updateDisplayEntities();
        }
        public void cleanup(){
            if(Main.PLUGIN.isEnabled()){INVENTORIES.remove(location.getBlock().getState());}else{
                for(Map.Entry<BlockState,AnvilInventoryCustom> entry:INVENTORIES.entrySet()){
                    if(INVENTORIES.get(entry.getKey())==this) {
                        INVENTORIES.remove(entry.getKey());
                        break;
                    }
                }//some bullshit we have to do for saving because when onDisable runs the plugin is disabled and we don't have world access ergo no .getState()
            }
        }
        public void onBreak(){
            leftDisplay.remove();leftDisplay=null;
            rightDisplay.remove();rightDisplay=null;
            Main.SCHEDULER.run(Main.PLUGIN,location,(_)->{//run is delayed by a tick, prevents items from splooging because of collision with the anvil
                ItemStack leftItem=getLeftItem();
                ItemStack rightItem=getRightItem();
                if(leftItem!=null) {location.getWorld().dropItem(location,leftItem);}
                if(rightItem!=null){location.getWorld().dropItem(location,rightItem);}
            });
        }
        @Override
        public @NonNull Inventory getInventory(){
            return this.inventory;
        }
        public @Nullable ItemStack getLeftItem() {return this.inventory.getItem(3);}
        public @Nullable ItemStack getRightItem(){return this.inventory.getItem(5);}
        private static final float offset=0.25f;
        public void updateDisplayEntities(){
            if(location==null){return;}
            Directional b=(Directional) location.getBlock().getBlockData();
            Vector3f left_offset;
            Vector3f right_offset;
            Vector3f scale=new Vector3f(0.25f,0.25f,0.25f);
            Axis axis;
            if((b.getFacing()==BlockFace.NORTH)||(b.getFacing()==BlockFace.SOUTH)){
                axis=Axis.Z;
            }else if((b.getFacing()==BlockFace.EAST)||(b.getFacing()==BlockFace.WEST)){
                axis=Axis.X;
            }else{Main.LOG.warning("anvil at "+location+" has unknown facing property "+b.getFacing());return;}
            AxisAngle4f leftRot=new AxisAngle4f((float)(PI/2),(axis==Axis.Z)?1:0,0,0);
            AxisAngle4f rightRot=new AxisAngle4f((float)(PI/2),(axis==Axis.X)?1:0,0,(axis==Axis.Z)?1:0);
            left_offset =new Vector3f(0.5f+(axis==Axis.X?offset:0),1,0.5f+(axis==Axis.Z?offset:0));
            right_offset=new Vector3f(0.5f-(axis==Axis.X?offset:0),1,0.5f-(axis==Axis.Z?offset:0));
            Objects.requireNonNullElseGet(leftDisplay,
                ()-> {
                    for (ItemDisplay e:location.getNearbyEntitiesByType(ItemDisplay.class,0.01)){
                        if(rightDisplay==e){continue;}
                        Main.LOG.info("reusing left item display");
                        return (leftDisplay=e);
                    }
                    Main.LOG.info("making new left item display");
                    return (leftDisplay=location.getWorld().spawn(location, ItemDisplay.class));
                }
            ).setTransformation(new Transformation(
                left_offset,
                leftRot,
                scale,
                rightRot
            ));
            leftDisplay.setItemStack(getLeftItem());
            Objects.requireNonNullElseGet(rightDisplay,
                ()-> {
                    for (ItemDisplay e:location.getNearbyEntitiesByType(ItemDisplay.class,0.01)){
                        if(leftDisplay==e){continue;}
                        Main.LOG.info("reusing right item display");
                        return (rightDisplay=e);
                    }
                    Main.LOG.info("making new right item display");
                    return (rightDisplay=location.getWorld().spawn(location, ItemDisplay.class));
                }
            ).setTransformation(new Transformation(
                right_offset,
                leftRot,
                scale,
                rightRot
            ));
            rightDisplay.setItemStack(getRightItem());
        }
    }
    public static final Map<BlockState,AnvilInventoryCustom> INVENTORIES =new HashMap<>();
    private static final @NotNull NamespacedKey ANVIL_COORDS_NSKEY=new NamespacedKey(Main.getPlugin(Main.class),"anvil_location");
    private static final @NotNull NamespacedKey ANVIL_INVENTORY_NSKEY=new NamespacedKey(Main.getPlugin(Main.class),"anvil_inventory");
    private static final @NotNull PersistentDataType<int[], int[]> ANVIL_COORDS_PERSISTENCE_TYPE=PersistentDataType.INTEGER_ARRAY;
    private static final @NotNull PersistentDataType<List<List<byte[]>>, List<List<byte[]>>> ANVIL_INVENTORY_PERSISTENCE_TYPE=PersistentDataType.LIST.listTypeFrom(PersistentDataType.LIST.byteArrays());
    private static final Material[] anvil_mats ={
            Material.ANVIL,Material.CHIPPED_ANVIL,Material.DAMAGED_ANVIL
    };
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
                if((lItem!=null)&&(!lItem.isEmpty())){l1.add(lItem.serializeAsBytes());}else{l1.add(ItemStack.of(Material.AIR).serializeAsBytes());}
                ItemStack rItem=v.getRightItem();
                if((rItem!=null)&&(!rItem.isEmpty())){l1.add(rItem.serializeAsBytes());}else{l1.add(ItemStack.of(Material.AIR).serializeAsBytes());}
                l.add(l1);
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
                        if(Arrays.stream(anvil_mats).anyMatch((m)->m.equals(key.getType()))){
                            if(items.size()==2){
                                INVENTORIES.put(key,new AnvilInventoryCustom(loc,ItemStack.deserializeBytes(items.get(0)),ItemStack.deserializeBytes(items.get(1))));
                                Main.LOG.info("Retrieved anvil data for "+key.getLocation());
                            }else{
                                Main.LOG.info("Too many items in anvil data at "+key.getLocation()+": "+items.size());
                            }
                        }else{
                            Main.LOG.warning("Found anvil data for a non-anvil block at "+key.getLocation()+" ("+key.getType()+"), discarding");
                        }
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
        if((location==null)||Arrays.stream(anvil_mats).noneMatch((a)->(a==location.getBlock().getType()))){
            return;
        }
        event.setCancelled(true);
        AnvilInventoryCustom inv=INVENTORIES.computeIfAbsent(
            location.getBlock().getState(),
            (_)->new AnvilInventoryCustom(location,null,null)
        );
        if(inv.user==null){
            inv.user=event.getPlayer().getUniqueId();
            event.getPlayer().openInventory(inv.getInventory());
        }else{
            event.getPlayer().sendActionBar(Component.text("This anvil is being used by "+inv.user).color(TextColor.color(Color.RED)));
        }
    }
    @EventHandler
    public void onCloseAnvil(InventoryCloseEvent event){
        if(!(event.getInventory().getHolder() instanceof AnvilInventoryCustom inv)) {
            return;
        }
        inv.user=null;
        inv.updateDisplayEntities();
    }
    @EventHandler
    public void onGuiClick(InventoryClickEvent event){
        ItemStack i=event.getCurrentItem();
        if((i!=null)&&i.equals(AnvilInventoryCustom.PLACEHOLDER_ITEM)){
            event.setCancelled(true);return;
        }
        if((event.getInventory().getHolder() instanceof AnvilInventoryCustom inv)&&(event.getClickedInventory()==inv.inventory)){
            inv.updateDisplayEntities();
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
