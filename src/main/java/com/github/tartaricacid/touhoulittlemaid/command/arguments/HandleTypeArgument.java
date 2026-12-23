package com.github.tartaricacid.touhoulittlemaid.command.arguments;

import com.google.common.collect.Lists;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.chat.Component;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class HandleTypeArgument implements SerializableArgument.ContextFree<String> {
    public static final DynamicCommandExceptionType ERROR_INVALID_VALUE = new DynamicCommandExceptionType(
            (obj) -> Component.translatable("argument.touhou_little_maid.handle_type.invalid", obj));
    private static final List<String> HANDLE_TYPES = Lists.newArrayList("set", "add", "min");
    public static final HandleTypeArgument INSTANCE = new HandleTypeArgument();
    public static final SerializableArgument.Type<HandleTypeArgument> SERIALIZER = SerializableArgument.singletonType(INSTANCE);

    private HandleTypeArgument() {
    }

    public static ArgumentType<String> argument() {
        return INSTANCE.toBrigadier();
    }

    public static String getType(CommandContext<CommandSourceStack> context, String name) {
        return context.getArgument(name, String.class);
    }

    @Override
    public SerializableArgument.Type<HandleTypeArgument> type() {
        return SERIALIZER;
    }

    @Override
    public String parse(StringReader reader) throws CommandSyntaxException {
        String arg = reader.readUnquotedString();
        int index = HANDLE_TYPES.indexOf(arg);
        if (index >= 0) {
            return HANDLE_TYPES.get(index);
        }
        throw ERROR_INVALID_VALUE.create(arg);
    }

    @Override
    public Collection<String> getExamples() {
        return HANDLE_TYPES;
    }

    @Override
    public CompletableFuture<Suggestions> listSuggestions(CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) {
        return SuggestionContext.suggest(HANDLE_TYPES, builder);
    }
}
