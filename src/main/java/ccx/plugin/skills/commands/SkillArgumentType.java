package ccx.plugin.skills.commands;

import ccx.plugin.skills.Skill;
import ccx.plugin.skills.SkillTree;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;
import org.jspecify.annotations.NonNull;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class SkillArgumentType implements CustomArgumentType<Skill,String> {
    public static SkillArgumentType type=new SkillArgumentType();
    private SkillArgumentType(){}
    @Override public @NonNull Skill parse(@NonNull StringReader reader)throws CommandSyntaxException{
        return Objects.requireNonNull(SkillTree.skills.get(reader.readString()),"skill issue?");
    }
    @Override public <S> @NonNull Skill parse(@NonNull StringReader reader,@NonNull S source)throws CommandSyntaxException{
        return CustomArgumentType.super.parse(reader,source);
    }
    @Override public @NonNull ArgumentType<String> getNativeType(){return StringArgumentType.string();}
    @Override public <S> @NonNull CompletableFuture<Suggestions> listSuggestions(@NonNull CommandContext<S> context, SuggestionsBuilder builder){
        SkillTree.skills.forEach((s,_)-> {
            String s1=builder.getInput().substring(builder.getStart());
            if(s.startsWith(s1)){builder.suggest(s.contains(" ")?"\""+s+"\"":s);}});
        return builder.buildFuture();
    }
}
