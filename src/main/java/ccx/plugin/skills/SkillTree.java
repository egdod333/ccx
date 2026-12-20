package ccx.plugin.skills;

import ccx.plugin.Main;
import org.bukkit.configuration.file.FileConfiguration;
import org.checkerframework.checker.units.qual.A;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.*;
import java.util.function.DoubleUnaryOperator;
import java.util.logging.Level;

public class SkillTree{
    private static final ArrayList<String> incomplete=new ArrayList<>();
    private static final HashMap<String,@Nullable Skill> skills=new HashMap<>();
    public static class Branch{
        Skill skill;
        Skill[] children;
    }
    @SuppressWarnings("unchecked") public static SkillTree[] registerSkills(FileConfiguration cfg){
        if(!cfg.contains("skill_trees")){Main.LOG.severe("Couldn't load skill trees!");return new SkillTree[]{};}
        ArrayList<SkillTree> out=new ArrayList<>();
        for(Map<String,Object> i: (List<Map<String,Object>>)cfg.get("skill_trees")){
            Map.Entry<String,Object> i1=i.entrySet().iterator().next();
            for(Object j:(ArrayList<Object>)i1.getValue()){
                Main.LOG.info(j.getClass()+":"+j);
            }
        }
        Main.LOG.info("what"+out);
        return out.toArray(SkillTree[]::new);
    }
    public record LevelRate(double mul, double exp) implements DoubleUnaryOperator{
        public static final LevelRate def=new LevelRate(1,0.5);
        @Override public double applyAsDouble(double v) {return Math.pow(v,exp)*mul;}
        public @NotNull Map<String, Object> serialize() {return Map.of("mul",mul,"exp",exp);}
        public static @NotNull LevelRate deserialize(@NotNull Map<@NotNull String,@NotNull Object> args) {return new LevelRate((Double)args.get("mul"),(Double)args.get("exp"));}
    }
    public record Skill(@NotNull String name,@Nullable Skill@Nullable[] cross_levels,@NotNull LevelRate@Nullable[] cross_rates){
        @SuppressWarnings("unchecked") public static Skill deserialize(Map<String,Object> args){
            String n=(String)args.get("name");
            return skills.computeIfAbsent(n,(_)->new Skill(n,
                ((List<String>)args.get("cross_levels")).stream().map((s)->{if(skills.containsKey(s)){return skills.get(s);}else{incomplete.add(n);return null;}}).toArray(Skill[]::new),
                ((List<Map<String,Object>>)args.get("cross_rates")).stream().map(LevelRate::deserialize).toArray(LevelRate[]::new)));
        }

    }
}
