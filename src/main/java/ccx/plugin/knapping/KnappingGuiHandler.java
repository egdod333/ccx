package ccx.plugin.knapping;

import ccx.plugin.Main;
import com.google.common.base.Preconditions;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.*;

public class KnappingGuiHandler implements Listener{
    public static ArrayList<KnappingRecipeGroup> recipeGroups=new ArrayList<>();
    @SuppressWarnings("unchecked") public static void loadRecipes(@NonNull FileConfiguration cfg){
        List<LinkedHashMap<LinkedHashMap<String,?>,List<LinkedHashMap<String,String>>>> recipes=(List<LinkedHashMap<LinkedHashMap<String,?>,List<LinkedHashMap<String,String>>>>)cfg.getList("knapping");
        Objects.requireNonNull(recipes);
        int cnt=0;
        for(LinkedHashMap<LinkedHashMap<String,?>,List<LinkedHashMap<String,String>>> i:recipes){
            for(Map.Entry<LinkedHashMap<String,?>,List<LinkedHashMap<String,String>>> e:i.entrySet()){
                LinkedHashMap<String,?> key=e.getKey();List<LinkedHashMap<String,String>> val=e.getValue();
                String main_str=(String)key.get("main_hand");
                Preconditions.checkArgument(main_str!=null,"Each knapping recipe group needs a main hand item");
                @NotNull ItemStack main_hand=Main.SERVER.getItemFactory().createItemStack(main_str);
                String fill_str=(String)key.get("fill");
                Preconditions.checkArgument(fill_str!=null,"Each knapping recipe group needs a fill item");
                @NotNull ItemStack fill=Main.SERVER.getItemFactory().createItemStack(fill_str);
                @Nullable ItemStack off_hand=key.containsKey("off_hand")?Main.SERVER.getItemFactory().createItemStack((String)key.get("off_hand")):null;
                Preconditions.checkArgument((key.containsKey("width")&&key.containsKey("height"))!=key.containsKey("dims"),"Each knapping recipe group needs a width and a height XOR dims (group for "+main_str+")");
                int width,height;
                if(key.containsKey("dims")){
                    ArrayList<Integer> vals=(ArrayList<Integer>)key.get("dims");
                    Preconditions.checkArgument(vals.size()==2,"Need an array of exactly 2 items for dims");
                    width =vals.get(0);
                    height=vals.get(1);
                }else {
                    width =(int)key.get("width");
                    height=(int)key.get("height");
                }
                boolean lenient=key.containsKey("lenient")&&(boolean)key.get("lenient");//default false
                Preconditions.checkArgument(key.containsKey("cost"),"Need to specify a cost per recipe");
                Object cost1=key.get("cost");
                int c_main,c_off=0;
                if(cost1 instanceof ArrayList<?> c){
                    Preconditions.checkArgument((c.size()==2)||(c.size()==1),"Need 1 or 2 cost parameters");
                    c_main=(int)c.get(0);c_off=(c.size()>1)?(int)c.get(1):0;
                }else{
                    c_main=(int)cost1;
                }
                KnappingRecipeGroup group=new KnappingRecipeGroup(main_hand,off_hand,fill,width,height,c_main,c_off,lenient);
                int c=0;
                for(LinkedHashMap<String,String> r:val){
                    String pattern=r.get("shape");
                    Preconditions.checkArgument(pattern!=null,"Each knapping recipe needs a pattern (recipe #"+c+" of group for "+main_str+")");
                    String result=r.get("result");
                    Preconditions.checkArgument(result!=null,"Each knapping recipe needs a result (recipe #"+c+" of group for "+main_str+")");
                    group.children.add(new KnappingRecipe(group,pattern,result));
                    c++;//wish you were here
                    cnt++;
                }
                for(KnappingRecipeGroup g:recipeGroups){//Objects.equals is null-safe
                    Preconditions.checkArgument(!(group.main.isSimilar(g.main)&&((g.off==group.off)||(Objects.equals(group.off,g.off)))),
                    "Cannot have duplicate recipe groups: group for "+g.main+" is the same as "+group.main);
                }
                recipeGroups.add(group);
            }
        }
        Main.LOG.info("Loaded "+recipeGroups.size()+" knapping recipe groups and "+cnt+" knapping recipes");
    }
    @EventHandler
    public void onClick(InventoryClickEvent event){
        if((event.getView().getTopInventory().getHolder() instanceof KnappingGui)&&event.getClickedInventory() instanceof PlayerInventory inv&&(
                (event.getSlot()==inv.getHeldItemSlot())||(event.getSlot()==40/*offhand slot*/)||(event.getClick()==ClickType.SWAP_OFFHAND))){
            event.setCancelled(true);return;//prevent item duplication and messing things up by swapping committed items
        }
        if((event.getClickedInventory()!=null)&&(event.getClickedInventory().getHolder() instanceof KnappingGui inv)){
            if(event.getClick()!=ClickType.LEFT){event.setCancelled(true);return;}
            inv.chip(event);
        }
    }
    @EventHandler
    public void onInteract(PlayerInteractEvent event){//i'm pretty sure it fires once per hand so we
        if(event.getAction()==Action.RIGHT_CLICK_AIR){//don't need to worry about which hand just pick one
            assert event.getHand()!=null;//can't be because only nulls when event.getAction==Action.PHYSICAL
            EntityEquipment eq=event.getPlayer().getEquipment();
            ItemStack main=eq.getItem(event.getHand());
            ItemStack off =eq.getItem(event.getHand().getOppositeHand());
            if(!main.isEmpty()){
                for(KnappingRecipeGroup recipe:recipeGroups){
                    if(main.isSimilar(recipe.main)&&off.isSimilar(recipe.off)){
                        if(main.getAmount()<recipe.cost_main){
                            event.getPlayer().sendActionBar(Component.text("You need "+recipe.cost_main+" ").append(recipe.main.displayName()).append(Component.text("s to do that")));
                            return;
                        }else if(off.getAmount()<recipe.cost_off){
                            event.getPlayer().sendActionBar(Component.text("You need "+recipe.cost_off+" ").append(recipe.off.displayName()).append(Component.text("s to do that")));
                            return;
                        }
                        event.getPlayer().openInventory(new KnappingGui(recipe).getInventory());
                    }
                }
            }
        }
    }
}
