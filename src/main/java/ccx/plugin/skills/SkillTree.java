package ccx.plugin.skills;

import ccx.plugin.Main;
import org.bukkit.configuration.file.FileConfiguration;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.function.DoubleUnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SkillTree{
    public static final HashMap<@NotNull String,@NotNull Skill> skills=new HashMap<>();
    @SuppressWarnings("unchecked") public static Skill[] registerSkills(FileConfiguration cfg){
        if(!cfg.contains("skill_trees")){Main.LOG.severe("Couldn't load skill trees!");return new Skill[]{};}
        ArrayList<Skill> roots=new ArrayList<>();
        for(Map<String,Object> i: (List<Map<String,Object>>)cfg.get("skill_trees")){
            Map.Entry<String,Object> i1=i.entrySet().iterator().next();
            for(Object j:(ArrayList<Object>)i1.getValue()){
                roots.add(Skill.deserialize(j));
            }
        }
        Main.LOG.info("what"+roots);
        return roots.toArray(Skill[]::new);
    }
    public record LevelRate(double mul, double exp) implements DoubleUnaryOperator{
        public static final LevelRate def=new LevelRate(1,0.5);
        @Override public double applyAsDouble(double v) {return Math.pow(v,exp)*mul;}
        public @NotNull Map<String, Object> serialize() {return Map.of("mul",mul,"exp",exp);}
        public static @NotNull LevelRate deserialize(@NotNull Map<@NotNull String,@NotNull Object> args){
            return new LevelRate(args.get("mul") instanceof Double d?d:(Integer)args.get("mul"),args.get("exp") instanceof Double d?d:(Integer)args.get("exp"));
        }
        public static @NotNull LevelRate deserialize(@NotNull String str){
            if(str.equals("default")){
                return def;
            }else{
                Matcher m=Pattern.compile("^([0-9]*\\.)?[0-9]+x\\^([0-9]*\\.)?[0-9]+$").matcher(str);
                Main.LOG.info(m.group(1)+"!!"+m.group(2));
                return new LevelRate(Double.parseDouble(m.group(1)),Double.parseDouble(m.group(2)));
            }

        }
    }
}
