package ccx.plugin;

import ccx.plugin.anvilsmithing.AnvilGui;
import com.google.common.base.Preconditions;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;

public class Util {
    public static ItemStack
            BACKGROUND_ITEM,
            INVALID_ITEM;
    public static void loadItems(FileConfiguration cfg){
        BACKGROUND_ITEM=cfg.getItemStack("anvils.background_item", Main.SERVER.getItemFactory().createItemStack("minecraft:light_gray_stained_glass_pane[minecraft:max_stack_size=1,minecraft:custom_name=\"\"]"));
        INVALID_ITEM   =cfg.getItemStack("anvils.invalid_item",   Main.SERVER.getItemFactory().createItemStack("minecraft:barrier[minecraft:max_stack_size=1,minecraft:custom_name=\"\"]"));
        BACKGROUND_ITEM.editMeta((i)->{
            i.setMaxStackSize(1);
            if(i.customName()==null){
                i.customName(Component.empty());
            }
        });
        INVALID_ITEM.editMeta((i)->{
            i.setMaxStackSize(1);
            if(i.customName()==null){
                i.customName(Component.empty());
            }
        });
    }
    public static boolean anyStrictEqualFast(Object[] arr, Object v){for(Object i:arr){if(v==i){return true;}}return false;}
    public static boolean anyEqualFast(Object[] arr,Object v){for(Object i:arr){if(v.equals(i)){return true;}}return false;}
}
