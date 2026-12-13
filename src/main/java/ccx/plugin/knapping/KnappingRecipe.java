package ccx.plugin.knapping;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public class KnappingRecipe implements Recipe{
    protected @NotNull ItemStack result;
    protected boolean @NotNull[] pattern;
    protected KnappingRecipeGroup parent;
    public KnappingRecipe(KnappingRecipeGroup parent,boolean[] pattern,@NotNull ItemStack result){
        this.parent=parent;
        this.pattern=Objects.requireNonNullElse(pattern,new boolean[parent.width*parent.height]);
        this.result=result;
    }
    @Override
    public @NotNull ItemStack getResult() {
        return result;
    }
}
