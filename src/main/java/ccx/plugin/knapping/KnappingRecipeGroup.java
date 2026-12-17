package ccx.plugin.knapping;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Objects;

public class KnappingRecipeGroup{
    protected int width,height,cost_main,cost_off;
    protected @NotNull ItemStack main,fill,off;
    protected boolean lenient;
    public @NotNull ArrayList<KnappingRecipe> children=new ArrayList<>();
    public KnappingRecipeGroup(@NotNull ItemStack main,@Nullable ItemStack off,@NotNull ItemStack fill,int width,int height,int cost_main,int cost_off,boolean lenient){
        this.main=main;this.off=Objects.requireNonNullElse(off,ItemStack.of(Material.AIR));this.fill=fill;this.width=width;this.height=height;
        this.cost_main=cost_main;this.cost_off=cost_off;this.lenient=lenient;
        fill.editMeta((i)->{
            i.setMaxStackSize(1);
            if(i.customName()==null){
                i.customName(Component.empty());
            }
        });
    }
}
