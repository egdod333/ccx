package ccx.plugin.knapping;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

public class KnappingRecipeGroup{
    protected int width,height;
    protected @Nullable ItemStack left,right;
    public KnappingRecipeGroup(@Nullable ItemStack left,@Nullable ItemStack right,int width,int height){
        this.left=left;this.right=right;this.width=width;this.height=height;
    }
}
