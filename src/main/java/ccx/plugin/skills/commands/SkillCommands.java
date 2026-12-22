package ccx.plugin.skills.commands;

import ccx.plugin.skills.Skill;
import ccx.plugin.skills.SkillTree;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public class SkillCommands {
    public static void registerCommands(FileConfiguration cfg, Commands cmd){
        cmd.register(Commands.literal("skills").executes((context)->{
            //to be implemented (gui)
            return 0;
        }).build());
        cmd.register(Commands.literal("skill").requires((src)->src.getSender().isOp()).then(
            Commands.literal("give").then(Commands.argument("player", ArgumentTypes.player()).then(Commands.argument("skill",SkillArgumentType.type).then(Commands.argument("amount", DoubleArgumentType.doubleArg()).executes((context)->{
                List<Player> players=context.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(context.getSource());
                for(Player p:players){
                    UUID id=p.getUniqueId();
                    double amt=context.getArgument("amount",Double.class);
                    String s=context.getArgument("skill", Skill.class).name;
                    SkillTree.getPlayerSkill(id,s).addXp(amt);
                    context.getSource().sendSuccess(Component.text("Gave "+p.getName()+" "+amt+" "+s+" xp"));
                }
                return 0;
            }))))).then(
            Commands.literal("remove").then(Commands.argument("player", ArgumentTypes.player()).then(Commands.argument("skill", StringArgumentType.string()).then(Commands.argument("amount",IntegerArgumentType.integer()).executes((context)->{
                List<Player> players=context.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(context.getSource());
                for(Player p:players){
                    UUID id=p.getUniqueId();
                    double amt=context.getArgument("amount",Double.class);
                    String s=context.getArgument("skill", Skill.class).name;
                    SkillTree.getPlayerSkill(id,s).addXp(-amt);
                    context.getSource().sendSuccess(Component.text("Removed "+amt+" "+s+" xp from "+p.getName()));
                }
                return 0;
            }))))).then(Commands.literal("get").then(Commands.argument("player",ArgumentTypes.player()).then(Commands.argument("skill",SkillArgumentType.type).executes((context)->{
                List<Player> players=context.getArgument("player", PlayerSelectorArgumentResolver.class).resolve(context.getSource());
                UUID id=players.getFirst().getUniqueId();
                String skill=context.getArgument("skill", Skill.class).name;
                if(SkillTree.players.get(id)==null){
                    context.getSource().sendFailure(Component.text("The player "+players.getFirst().getName()+" doesn't have any skills"));
                    return 1;
                }
                if(SkillTree.players.get(id).get(skill)==null){
                    context.getSource().sendFailure(Component.text("The player "+players.getFirst().getName()+" doesn't have the skill "+skill));
                    return 1;
                }
                context.getSource().sendFailure(Component.text("The player "+players.getFirst().getName()+" has "+SkillTree.players.get(id).get(skill).xp+" "+skill+" ("+SkillTree.players.get(id).get(skill)+")"));
                return 0;
            })))
        ).build());
    }
}
