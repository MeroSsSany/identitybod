package dev.merosssany.identitybod.registry.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.merosssany.identitybod.MorphHandler;
import dev.merosssany.identitybod.event.DragonIdentityFixApplier;
import net.Gabou.identity2.util.EntityAccessor;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

public class ModCommands {
    
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("identitybod")
                .then(Commands.literal("age")
                        // /identitybod age <stage>
                        .then(Commands.argument("stage", IntegerArgumentType.integer(0, 3))
                                .executes(ModCommands::setAgeSelf)
                                // /identitybod age <stage> <players>
                                .then(Commands.argument("players", DragonPlayerArgument.players())
                                        .requires(src -> src.hasPermission(2))
                                        .executes(ModCommands::setAgeWithPlayer)
                                )
                        )
                )
                .then(
                        Commands.literal("refresh")
                                .requires(commandSourceStack -> commandSourceStack.hasPermission(1))
                                .then(
                                        Commands.argument("players", DragonPlayerArgument.players())
                                                .executes(ModCommands::refresh)
                                )
                ).then(
                        Commands.literal("affection")
                                .requires(commandSourceStack -> commandSourceStack.hasPermission(2))
                                .then(
                                        Commands.argument("dragon", EntityArgument.entity())
                                                .then(
                                                        Commands.argument("player", EntityArgument.player())
                                                                .executes(ModCommands::getAffection)
                                                                .then(
                                                                        Commands.argument("level", IntegerArgumentType.integer(0, 1000))
                                                                                .executes(ModCommands::setAffection)
                                                                )
                                                )
                                
                                )
                )
        );
    }
    
    private static int setAffection(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        DragonBase dragon = DragonEntityArgument.getDragon(context, "dragon");
        int level = IntegerArgumentType.getInteger(context, "level");
        
        dragon.setAffection(player.getUUID(), level);
        
        context.getSource().sendSuccess(() ->
                        Component.literal("Set ")
                                .append(dragon.getDisplayName().copy().withStyle(ChatFormatting.GOLD))
                                .append("'s affection of player ")
                                .append(player.getDisplayName().copy().withStyle(ChatFormatting.AQUA))
                                .append(" to ")
                                .append(Component.literal(String.valueOf(level)).withStyle(ChatFormatting.YELLOW))
                , true);
        
        return 1;
    }
    
    private static int getAffection(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        DragonBase dragon = DragonEntityArgument.getDragon(context, "dragon");
        
        context.getSource().sendSuccess(() ->
                        Component.empty().append(
                                dragon.getDisplayName().copy().withStyle(ChatFormatting.GOLD)
                                        .append("'s affection with player ")
                                        .append(player.getDisplayName().copy().withStyle(ChatFormatting.AQUA))
                                        .append(" is ")
                                        .append(Component.literal(String.valueOf(dragon.getAffection(player.getUUID()))).withStyle(ChatFormatting.YELLOW))),
                false);
        
        return 1;
    }
    
    private static int refresh(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<ServerPlayer> players = DragonPlayerArgument.getPlayers(ctx, "players");
        ctx.getSource().sendSuccess(() -> Component.literal("Refreshing NBT data for " + players.size() + " player" + (players.size() > 1? "s" : "")), false);
        int success = 0;
        
        for (ServerPlayer player : players) {
            if (MorphHandler.isDragon(player)) {
                DragonBase dragon = MorphHandler.getDragonIdentity(player);
                
                DragonIdentityFixApplier.updateFromNBT(dragon, player);
                player.sendSystemMessage(
                        Component.literal("[Identity: BoD] ").withStyle(ChatFormatting.GOLD)
                                .append(Component.literal("Refreshed your dragon's NBT from the server."))
                );
                success++;
            }
        }
        
        int finalSuccess = success;
        ctx.getSource().sendSuccess(() -> Component.literal("Successfully refreshed NBT data for " + finalSuccess + " player" + (finalSuccess > 1? "s" : "")), false);
        return 1;
    }
    
    private static int setAgeSelf(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        int stage = IntegerArgumentType.getInteger(ctx, "stage");
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        
        if (MorphHandler.isDragon(player)) {
            DragonBase dragon = MorphHandler.getDragonIdentity(player);
            dragon.setGrowthStage(stage);
            ((EntityAccessor) player).getCustomData().putInt("identitybod_dragon_stage", stage);
            DragonIdentityFixApplier.updateFromNBT(dragon, player);
            ctx.getSource().sendSuccess(() -> Component.literal("Growth stage set to " + stage), false);
            return 1;
        }
        return 0;
    }
    
    private static int setAgeWithPlayer(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        int stage = IntegerArgumentType.getInteger(ctx, "stage");
        for (ServerPlayer player : DragonPlayerArgument.getPlayers(ctx, "players")) {
            if (MorphHandler.isDragon(player)) {
                DragonBase dragon = MorphHandler.getDragonIdentity(player);
                dragon.setGrowthStage(stage);
                ((EntityAccessor) player).getCustomData().putInt("identitybod_dragon_stage", stage);
                DragonIdentityFixApplier.updateFromNBT(dragon, player);
            }
        }
        ctx.getSource().sendSuccess(() -> Component.literal("Growth stage set to " + stage), false);
        return 1;
    }
}