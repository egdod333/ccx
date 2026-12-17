package ccx.plugin.knapping;

import ccx.plugin.Main;
import com.google.common.base.Preconditions;
import com.google.common.primitives.Booleans;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.jetbrains.annotations.NotNull;

import java.io.StringReader;
import java.util.Arrays;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class KnappingRecipe implements Recipe{
    protected @NotNull ItemStack result;
    protected boolean @NotNull[] pattern;
    protected @NotNull KnappingRecipeGroup parent;
    public KnappingRecipe(KnappingRecipeGroup parent,boolean[] pattern,@NotNull ItemStack result){
        this.parent=parent;
        this.pattern=Objects.requireNonNullElse(pattern,new boolean[parent.width*parent.height]);
        this.result=result;
    }
    public KnappingRecipe(@NotNull KnappingRecipeGroup parent,@NotNull String pattern,@NotNull String result){
        Objects.requireNonNull(Main.SERVER);
        this.parent=parent;
        this.pattern=new boolean[parent.width*parent.height];
        int i=0;
        String s=Arrays.stream(pattern.split("\\s")).reduce((a,b)->a+b).get();//baaah it doesn't matter
        Preconditions.checkArgument(s.length() == (parent.width * parent.height),"Pattern length doesn't match");
        for(byte j:s.getBytes()){
            this.pattern[i]=j=='X';i++;
        }
        this.result=Main.SERVER.getItemFactory().createItemStack(result);
    }
    @Override public @NotNull ItemStack getResult(){return result;}
}
