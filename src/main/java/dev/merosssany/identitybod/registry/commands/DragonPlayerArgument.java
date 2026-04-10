package dev.merosssany.identitybod.registry.commands;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.merosssany.identitybod.MorphHandler;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.concurrent.CompletableFuture;

public class DragonPlayerArgument implements ArgumentType<EntitySelector> {
    private final EntityArgument internal;

    public DragonPlayerArgument() {
        // We wrap the standard multiple-player argument
        this.internal = EntityArgument.players();
    }

    public static DragonPlayerArgument players() {
        return new DragonPlayerArgument();
    }

    @Override
    public EntitySelector parse(StringReader reader) throws CommandSyntaxException {
        // Let the standard EntityArgument handle the @a, @p, or Name parsing
        return internal.parse(reader);
    }

    public static Collection<ServerPlayer> getPlayers(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException {
        // Filter the results to ONLY include players who are dragons
        return EntityArgument.getPlayers(context, name).stream()
                .filter(MorphHandler::isDragon)
                .toList();
    }

    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        // Optional: Filter the tab-completion list to only show dragon players
        if (context.getSource() instanceof CommandSourceStack source) {
            return SharedSuggestionProvider.suggest(
                source.getLevel().players().stream()
                    .filter(MorphHandler::isDragon)
                    .map(player -> player.getGameProfile().getName()),
                builder
            );
        }
        return Suggestions.empty();
    }
}