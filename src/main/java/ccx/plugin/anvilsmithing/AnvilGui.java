package ccx.plugin.anvilsmithing;

import ccx.plugin.Main;
import com.google.common.primitives.Bytes;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.event.Listener;
import org.bukkit.inventory.*;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.Nullable;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import org.jspecify.annotations.NonNull;

import java.util.*;

import ccx.plugin.Util;
import static java.lang.Math.PI;

public class AnvilGui implements Listener {
    public static class AnvilInventoryCustom implements InventoryHolder {
        public static ItemStack
                BACKGROUND_ITEM,
                INVALID_ITEM;
        public static final ItemStack[] CRAFT_BTNS =new ItemStack[8];
        public static boolean immovable(ItemStack i){return i.equals(BACKGROUND_ITEM)||i.equals(INVALID_ITEM)||Util.anyEqualFast(CRAFT_BTNS,i);}
        public UUID user=null;
        public Location location;
        public ItemDisplay leftDisplay=null,rightDisplay=null;
        protected final Inventory inventory;
        protected final Inventory craftingInventory;
        protected final ArrayList<Byte> btn_seq=new ArrayList<>();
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
            if(Main.PLUGIN.isEnabled()){AnvilGuiHandler.INVENTORIES.remove(location.getBlock().getState());}else{
                for(Map.Entry<BlockState,AnvilInventoryCustom> entry:AnvilGuiHandler.INVENTORIES.entrySet()){
                    if(AnvilGuiHandler.INVENTORIES.get(entry.getKey())==this) {
                        AnvilGuiHandler.INVENTORIES.remove(entry.getKey());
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
}
