package ccx.plugin.knapping;

import ccx.plugin.Main;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.*;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Arrays;

import static ccx.plugin.Util.BACKGROUND_ITEM;

public class KnappingGui implements InventoryHolder{
    private final @NotNull Inventory inventory;
    private final @NotNull KnappingRecipeGroup recipe;
    private final int output_slot;
    private final boolean@NotNull[] pattern;
    boolean paid;
    boolean empty=false;
    @Override public @NotNull Inventory getInventory(){return inventory;}
    public KnappingGui(@NonNull KnappingRecipeGroup recipe){
        this.recipe=recipe;
        if((recipe.height==3)&&(recipe.width==3)){
            inventory=Main.SERVER.createInventory(this,InventoryType.WORKBENCH);
            for(int i=1;i<10;i++){inventory.setItem(i,recipe.fill);}
            output_slot=0;
        }else if((recipe.height<=4)&&(recipe.width<=5)){
            inventory=Main.SERVER.createInventory(this,9*(recipe.height+2));
            for(int i=0;i<9;i++){inventory.addItem(BACKGROUND_ITEM);}
            for(int i=0;i<recipe.height;i++){
                inventory.addItem(BACKGROUND_ITEM);
                for(int j=0;j<recipe.width;j++){inventory.addItem(recipe.fill);}
                for(int j=0;j<(8-recipe.width);j++){inventory.addItem(BACKGROUND_ITEM);}
            }
            for(int i=0;i<9;i++){inventory.addItem(BACKGROUND_ITEM);}
            output_slot=(recipe.height/2)*9+6;
            inventory.setItem(output_slot,null);
        }else{
            throw new IllegalArgumentException("Knapping recipe is too big! We can only fit 5x4 in a chest inventory, requested "+recipe.width+"x"+recipe.height+"!");
        }
        pattern=new boolean[recipe.height*recipe.width];
        Arrays.fill(pattern,true);
        paid=recipe.lenient;
    }
    private void enactCosts(InventoryClickEvent event){
        if(event.getView().getBottomInventory() instanceof PlayerInventory inv){
            inv.getItemInMainHand().add(-recipe.cost_main);
            inv.getItemInOffHand() .add(-recipe.cost_off );
        }else{
            throw new IllegalStateException("Only a playerinventory can open a knapping view!");
        }
        paid=true;
    }
    public void chip(InventoryClickEvent event){
        if(empty){event.setCancelled(true);return;}
        if(!paid){enactCosts(event);}
        int index=event.getSlot();
        if(index==output_slot){
            if(recipe.lenient||!paid){enactCosts(event);}
            ItemStack i=event.getCurrentItem();
            ItemStack[] contents=inventory.getStorageContents();
            Arrays.fill(contents,BACKGROUND_ITEM);
            inventory.setStorageContents(contents);
            event.setCurrentItem(i);
            empty=true;
            return;
        }
        event.setCancelled(true);
        if((event.getCurrentItem()==null)||!event.getCurrentItem().equals(recipe.fill)){return;}
        int m_index;//matric index
        if(output_slot==0){
            inventory.setItem(index,null);
            m_index=index-1;
        }else{
            inventory.setItem(index,null);
            index-=9;
            m_index=((index%9)-1)+((index/9)*recipe.width);
        }
        if(m_index>=pattern.length){return;}
        pattern[m_index]=false;
        inventory.setItem(index,BACKGROUND_ITEM);
        checkOutput();
    }
    public void checkOutput(){
        for(KnappingRecipe i:recipe.children){
            if(Arrays.equals(pattern,i.pattern)){
                inventory.setItem(output_slot,i.getResult());
                break;
            }
        }
    }
}