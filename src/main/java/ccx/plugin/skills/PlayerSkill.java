package ccx.plugin.skills;

import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.constructor.AbstractConstruct;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.representer.Representer;
import org.yaml.snakeyaml.nodes.Tag;

import java.util.Map;
import java.util.UUID;

public class PlayerSkill{
    private final UUID player;
    public final Skill skill;
    public double xp;
    public PlayerSkill(UUID p,Skill s,double xp){player=p;skill=s;this.xp=xp;}
    public PlayerSkill(UUID p,Skill s){this(p,s,0);}
    public void addXp(double a){
        xp+=a;
        if((skill.children==null)||(skill.children_share==null)){return;}
        for(Skill child:skill.children){SkillTree.getPlayerSkill(player,child.name).addXpNoCross(skill.children_share.applyAsDouble(a));}
    }
    public void addXpNoCross(double a){xp+=a;}
    public static @NotNull PlayerSkill deserialize(UUID id,Map<String, Object> m){
        String p=(String)m.get("skill");
        return new PlayerSkill(id,SkillTree.skills.get(p),(double)m.get("xp"));
    }
    @SuppressWarnings("unchecked") public static PlayerSkill deserialize(UUID id,Object o){
        if(o instanceof Map<?,?> m){return deserialize(id,(Map<String, Object>)m);}else{throw new IllegalArgumentException("need a map twin");}
    }
    public @NonNull String toString(){return (skill==null?"null":skill.name)+"@"+xp;}
    private static final Tag PLAYERSKILL_TAG=new Tag("!playerskill");
    public static class PlayerSkillRepresenter extends Representer {//https://codeberg.org/snakeyaml/snakeyaml/wiki/Documentation#dumping-yaml
        public PlayerSkillRepresenter(){super(new DumperOptions());
            representers.put(PlayerSkill.class,data->{
                PlayerSkill d=(PlayerSkill)data;
                return representMapping(PLAYERSKILL_TAG,Map.of("skill",d.skill.name,"xp",d.xp),DumperOptions.FlowStyle.AUTO);
            });}
    }
    public static class PlayerSkillConstructor extends Constructor{
        public PlayerSkillConstructor(UUID player){super(new LoaderOptions());
            yamlConstructors.put(PLAYERSKILL_TAG,new AbstractConstruct(){
                @Override public Object construct(Node node){
                    Map<Object,Object> v=constructMapping((MappingNode)node);
                    return PlayerSkill.deserialize(player,v);
                }
            });
        }
    }
}
