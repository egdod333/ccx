package ccx.plugin.anvilsmithing;

import ccx.plugin.Main;
import com.google.common.base.Preconditions;
import com.google.common.primitives.Bytes;
import com.google.common.primitives.Ints;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.*;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Directional;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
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
    private static Material[] anvil_mats;
    private static Material[] hammer_mats;
    private static boolean anyStrictEqualFast(Object[] arr,Object v){for(Object i:arr){if(v==i){return true;}}return false;}
    private static boolean anyEqualFast(Object[] arr,Object v){for(Object i:arr){if(v.equals(i)){return true;}}return false;}
    public static class AnvilInventoryCustom implements InventoryHolder {
        private static ItemStack
                BACKGROUND_ITEM,
                INVALID_ITEM;
        public static final ItemStack[] CRAFT_BTNS =new ItemStack[8];
        public static boolean immovable(ItemStack i){return i.equals(BACKGROUND_ITEM)||i.equals(INVALID_ITEM)||anyEqualFast(CRAFT_BTNS,i);}
        public UUID user=null;
        public Location location;
        public ItemDisplay leftDisplay=null,rightDisplay=null;
        private final Inventory inventory;
        private final Inventory craftingInventory;
        private final ArrayList<Byte> btn_seq=new ArrayList<>();
        public AnvilInventoryCustom(Location loc,ItemStack left,ItemStack right){
            location=loc;
            inventory=Main.SERVER.createInventory(this,9,Component.text("Anvil"));
            inventory.setStorageContents(new ItemStack[]{
                    BACKGROUND_ITEM, BACKGROUND_ITEM, BACKGROUND_ITEM,
                (left==null)?ItemStack.of(Material.AIR):left, BACKGROUND_ITEM,(right==null)?ItemStack.of(Material.AIR):right,
                    BACKGROUND_ITEM, BACKGROUND_ITEM, BACKGROUND_ITEM,});
            craftingInventory=Main.SERVER.createInventory(this,9*4,Component.text("Anvil (Crafting)"));
            craftingInventory.addItem(
                    BACKGROUND_ITEM, BACKGROUND_ITEM, BACKGROUND_ITEM,
                    getLeftOrInvalid(), BACKGROUND_ITEM,getRightOrInvalid(),//no .clone() no prablem
                    BACKGROUND_ITEM, BACKGROUND_ITEM, BACKGROUND_ITEM,
                    BACKGROUND_ITEM,CRAFT_BTNS[0],CRAFT_BTNS[1],CRAFT_BTNS[2], BACKGROUND_ITEM,CRAFT_BTNS[4],CRAFT_BTNS[5],CRAFT_BTNS[6], BACKGROUND_ITEM,
                    BACKGROUND_ITEM,CRAFT_BTNS[3], BACKGROUND_ITEM, BACKGROUND_ITEM, BACKGROUND_ITEM,CRAFT_BTNS[7], BACKGROUND_ITEM,
                    BACKGROUND_ITEM, BACKGROUND_ITEM, BACKGROUND_ITEM, BACKGROUND_ITEM, BACKGROUND_ITEM, BACKGROUND_ITEM, BACKGROUND_ITEM, BACKGROUND_ITEM, BACKGROUND_ITEM
            );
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
        public @NonNull Inventory getInventory(){return inventory;}
        public @Nullable ItemStack getLeftItem() {return inventory.getItem(3);}
        public @Nullable ItemStack getRightItem(){return inventory.getItem(5);}
        public @NonNull ItemStack getLeftOrInvalid() {ItemStack out=inventory.getItem(3);if((out==null)||(out.isEmpty())){return INVALID_ITEM;}return out;}
        public @NonNull ItemStack getRightOrInvalid(){ItemStack out=inventory.getItem(5);if((out==null)||(out.isEmpty())){return INVALID_ITEM;}return out;}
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
                        return (leftDisplay=e);
                    }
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
                        return (rightDisplay=e);
                    }
                    return (rightDisplay=location.getWorld().spawn(location, ItemDisplay.class));
                }
            ).setTransformation(new Transformation(
                right_offset,
                leftRot,
                scale,
                rightRot
            ));
            rightDisplay.setItemStack(getRightItem());
            craftingInventory.setItem(3,getLeftItem());
            craftingInventory.setItem(5,getRightItem());
        }
        public void updateCraftingInventory(){
            btn_seq.clear();
            craftingInventory.setItem(3,getLeftOrInvalid());
            craftingInventory.setItem(5,getRightOrInvalid());
        }
        public void checkCrafting(){
            byte[] tmp=Bytes.toArray(btn_seq);//least efficient possible check ever (kills myself)
            for(int i=0;i<AnvilCraftingRecipes.ins0.length;i++){
                if((AnvilCraftingRecipes.ins0[i].equals(getLeftItem())&&AnvilCraftingRecipes.ins1[i].equals(getRightItem()))||(AnvilCraftingRecipes.ins0[i].equals(getRightItem())&&AnvilCraftingRecipes.ins1[i].equals(getLeftItem()))){
                    if(Arrays.equals(tmp, AnvilCraftingRecipes.seqs[i])){
                        inventory.setItem(3,AnvilCraftingRecipes.outs[i]);
                        inventory.setItem(5,ItemStack.of(Material.AIR));
                        updateCraftingInventory();
                    }
                }
            }
        }
    }
    public static void loadItemsFromConfig(FileConfiguration cfg){
        anvil_mats=cfg.getStringList("anvils.anvil_blocks").stream().map(Material::matchMaterial).toArray(Material[]::new);
        Preconditions.checkArgument(anvil_mats.length>0,"Couldn't load anvils.anvil_blocks from config.yaml");

        hammer_mats=cfg.getStringList("anvils.hammer_items").stream().map(Material::matchMaterial).toArray(Material[]::new);
        Preconditions.checkArgument(hammer_mats.length>0,"Couldn't load anvils.hammer_items from config.yaml");
        AnvilInventoryCustom.BACKGROUND_ITEM=cfg.getItemStack("anvils.background_item",Main.SERVER.getItemFactory().createItemStack("minecraft:light_gray_stained_glass_pane[minecraft:max_stack_size=1,minecraft:custom_name=\"\"]"));
        AnvilInventoryCustom.INVALID_ITEM   =cfg.getItemStack("anvils.invalid_item",   Main.SERVER.getItemFactory().createItemStack("minecraft:barrier[minecraft:max_stack_size=1,minecraft:custom_name=\"\"]"));
        for (int i=0;i<8;i++){
            AnvilInventoryCustom.CRAFT_BTNS[i]=cfg.getItemStack("anvils.button_items["+i+"]",Main.SERVER.getItemFactory().createItemStack("minecraft:lime_stained_glass_pane[minecraft:max_stack_size=1,minecraft:custom_name=\""+i+"\"]"));
        }
    }
    public static final Map<BlockState,AnvilInventoryCustom> INVENTORIES =new HashMap<>();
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
                            INVENTORIES.put(key,new AnvilInventoryCustom(loc,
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
        if((location==null)||!anyStrictEqualFast(anvil_mats,location.getBlock().getBlockData().getMaterial())){return;}
        event.setCancelled(true);
        AnvilInventoryCustom inv=INVENTORIES.computeIfAbsent(
            location.getBlock().getState(),
            (_)->new AnvilInventoryCustom(location,null,null)
        );
        if(inv.user==null){
            inv.user=event.getPlayer().getUniqueId();
            if(anyStrictEqualFast(hammer_mats,event.getPlayer().getInventory().getItemInMainHand().getType())){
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
        if(!(event.getInventory().getHolder() instanceof AnvilInventoryCustom inv)){return;}
        inv.user=null;
        inv.updateDisplayEntities();
        inv.updateCraftingInventory();
    }
    @EventHandler
    public void onGuiClick(InventoryClickEvent event){
        ItemStack i=event.getCurrentItem();
        if((i!=null)&&AnvilInventoryCustom.immovable(i)){
            event.setCancelled(true);
        }
        if((event.getInventory().getHolder() instanceof AnvilInventoryCustom inv)){
            if(event.getInventory()==inv.craftingInventory){
                byte btn=0;
                for(ItemStack j:AnvilInventoryCustom.CRAFT_BTNS){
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
