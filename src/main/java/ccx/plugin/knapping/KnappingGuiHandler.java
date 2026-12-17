package ccx.plugin.knapping;

import ccx.plugin.Main;
import com.google.common.base.Preconditions;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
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
                Preconditions.checkArgument(key.containsKey("width")&&key.containsKey("height"),"Each knapping recipe group needs a width and a height (group for "+main_str+")");
                int width=(int)key.get("width"),height=(int)key.get("height");
                KnappingRecipeGroup group=new KnappingRecipeGroup(main_hand,off_hand,fill,width,height);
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
        if((event.getClickedInventory()!=null)&&(event.getClickedInventory().getHolder() instanceof KnappingGui inv)){
            inv.chip(event);
        }
    }
    @EventHandler
    public void onInteract(PlayerInteractEvent event){
        if(event.getAction()==Action.RIGHT_CLICK_AIR){
            assert event.getHand()!=null;//can't be because only nulls when event.getAction==Action.PHYSICAL
            EntityEquipment eq=event.getPlayer().getEquipment();
            ItemStack main=eq.getItem(event.getHand());
            ItemStack off =eq.getItem(event.getHand().getOppositeHand());
            if(!main.isEmpty()){
                for(KnappingRecipeGroup recipe:recipeGroups){
                    if(main.isSimilar(recipe.main)&&off.isSimilar(recipe.off)){
                        event.getPlayer().openInventory(new KnappingGui(recipe).getInventory());
                    }
                }
            }
        }
    }
}
