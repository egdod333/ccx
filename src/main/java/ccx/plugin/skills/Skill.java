package ccx.plugin.skills;

import com.google.common.base.Preconditions;
import org.apache.commons.lang3.ArrayUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static ccx.plugin.skills.SkillTree.skills;

public record Skill(@NotNull String name,@NotNull Skill@Nullable[] children,@Nullable SkillTree.LevelRate children_share,@NotNull Skill@Nullable[] cross_levels, @NotNull SkillTree.LevelRate @Nullable[] cross_rates){
    private Skill(String name){this(name,null,null,null,null);}
    @SuppressWarnings("unchecked") public static Skill deserialize(Map<String,Object> args){
        String n=(String)args.get("name");
        Skill newS=new Skill(n,
            args.containsKey("children")?((List<Object>)args.get("children")).stream().map(Skill::deserialize).toArray(Skill[]::new):null,
            args.containsKey("children_share")?SkillTree.LevelRate.deserialize((Map<String,Object>)args.get("children_share")):null,
            args.containsKey("cross_levels")?((List<String>)args.get("cross_levels")).stream().map((s)->skills.computeIfAbsent(s,Skill::new)).toArray(Skill[]::new):null,
            args.containsKey("cross_rates")?((List<Map<String,Object>>)args.get("cross_rates")).stream().map(SkillTree.LevelRate::deserialize).toArray(SkillTree.LevelRate[]::new):null
        );
        return Objects.requireNonNullElse(
            skills.computeIfPresent(n,(_,skill)->merge(skill,newS)),
            newS
        );
    }
    private static @NotNull Skill merge(@NotNull Skill a,@NotNull Skill b){
        Preconditions.checkArgument(a.name.equals(b.name),"Skill name mismatch!");
        Preconditions.checkArgument((a.cross_levels==null)||(b.cross_levels==null)||(Arrays.mismatch(a.cross_levels,b.cross_levels)==0),"Skill cross level definition overlap!");
        Preconditions.checkArgument((a.cross_rates==null)||(b.cross_rates==null)||(Arrays.mismatch(a.cross_rates,b.cross_rates)==0),"Skill cross level rate definition overlap!");
        Preconditions.checkArgument((a.children==null)||(b.children==null)||(Arrays.mismatch(a.children,b.children)==0),"Skill child definition overlap!");
        return new Skill(a.name,ArrayUtils.addAll(a.children,b.children),a.children_share,ArrayUtils.addAll(a.cross_levels,b.cross_levels),ArrayUtils.addAll(a.cross_rates,b.cross_rates));
    }
    public static @NotNull Skill deserialize(@NotNull String args){
        return Objects.requireNonNullElse(
                skills.computeIfPresent(args,
                    (_,skill)-> {
                        Preconditions.checkArgument(args.equals(skill.name),"Skill name mismatch");
                        return skill;
                    }
                ),
                new Skill(args)
        );
    }
    @SuppressWarnings("unchecked") public static Skill deserialize(Object args){
        if(args instanceof String s){return deserialize(s);}
        else if(args instanceof Map<?,?> m){return deserialize((Map<String,Object>)m);}
        else{throw new IllegalArgumentException("need a string or map");}
    }
    @Override public @NotNull String toString(){
        return "Skill "+name+":{"+Arrays.toString(children)+"}";
    }
}