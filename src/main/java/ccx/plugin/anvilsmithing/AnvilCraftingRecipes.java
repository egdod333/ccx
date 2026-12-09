package ccx.plugin.anvilsmithing;

import ccx.plugin.Main;
import com.google.common.base.Preconditions;
import com.google.common.primitives.Bytes;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class AnvilCraftingRecipes {
    public static ArrayList<ItemStack> ins0=new ArrayList<>(),ins1=new ArrayList<>(),outs=new ArrayList<>();
    public static ArrayList<byte[]> seqs=new ArrayList<>();
    private static ItemStack getItem(Object v){
        if(v instanceof LinkedHashMap<?,?> v1){
            ItemStack out=Main.SERVER.getItemFactory().createItemStack((String)v1.get("item"));
            out.setAmount((int)v1.get("cnt"));
            return out;
        }else{
            return Main.SERVER.getItemFactory().createItemStack((String)v);
        }
    }
    @SuppressWarnings("unchecked")//sybau
    public static void loadRecipes(FileConfiguration cfg){
        List<LinkedHashMap<?,?>> list=(List<LinkedHashMap<?,?>>)cfg.getList("anvils.recipes");
        Preconditions.checkArgument(list!=null,"Couldn't find anvils.recipes in config.yaml");
        for(LinkedHashMap<?,?> map:list){
            ItemStack in0=null,in1=null,out=null;
            byte[] seq=null;
            for(Map.Entry<?,?> i:map.entrySet()){
                if(i.getKey().equals("in1")){
                    in0=getItem(i.getValue());
                }else if(i.getKey().equals("in2")){
                    in1=getItem(i.getValue());
                }else if(i.getKey().equals("out")){
                    out=getItem(i.getValue());
                }else if(i.getKey().equals("seq")){
                    seq=Bytes.toArray((ArrayList<Integer>)i.getValue());
                }
            }
            Preconditions.checkArgument(out!=null,"Need an output for every anvil recipe");
            Preconditions.checkArgument(in0!=null,"Need at least 1 input for anvil recipe outputting "+out);
            if(in1==null){in1=ItemStack.of(Material.AIR);}
            Preconditions.checkArgument((seq!=null)&&(seq.length>0),"Need a button sequence for anvil recipe outputting "+out);
            ins0.add(in0);ins1.add(in1);outs.add(out);seqs.add(seq);
        }
    }
}
