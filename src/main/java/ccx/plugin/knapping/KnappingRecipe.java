package ccx.plugin.knapping;

import ccx.plugin.Main;
import com.google.common.base.Preconditions;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

public class KnappingRecipe implements Recipe{
    protected @NotNull ItemStack result;
    protected boolean @NotNull[] pattern;
    protected @NotNull KnappingRecipeGroup parent;
    public KnappingRecipe(@NotNull KnappingRecipeGroup parent,@NotNull String pattern,@NotNull String result){
        Objects.requireNonNull(Main.SERVER);
        this.parent=parent;
        this.pattern=new boolean[parent.width*parent.height];
        int i=0;
        Optional<String> opt=Arrays.stream(pattern.split("\\s")).reduce((a, b)->a+b);//throw
        Preconditions.checkArgument(opt.isPresent(),"Couldn't parse knappping pattern");
        String s=opt.get();
        Preconditions.checkArgument(s.length() == (parent.width * parent.height),"Pattern length doesn't match");
        for(byte j:s.getBytes()){
            this.pattern[i]=j=='X';i++;
        }
        this.result=Main.SERVER.getItemFactory().createItemStack(result);
    }
    @Override public @NotNull ItemStack getResult(){return result;}
}
