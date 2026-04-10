package dev.merosssany.identitybod.registry.commands;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class DragonEntityArgument implements ArgumentType<EntitySelector> {
    private static final DynamicCommandExceptionType NOT_A_DRAGON = new DynamicCommandExceptionType(
            (name) -> Component.literal("Entity " + name + " is not a dragon!")
    );
    
    private final EntityArgument internal;
    
    private DragonEntityArgument(boolean single) {
        if (single) internal = EntityArgument.entity();
        else internal = EntityArgument.entities();
    }
    
    public static DragonEntityArgument dragon() {
        return new DragonEntityArgument(true);
    }
    
    public static DragonEntityArgument dragons() {
        return new DragonEntityArgument(false);
    }
    
    @Override
    public EntitySelector parse(StringReader stringReader) throws CommandSyntaxException {
        return internal.parse(stringReader);
    }
    
    @Override
    public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
        if (context.getSource() instanceof CommandSourceStack source) {
            Entity executor = source.getEntity();
            if (executor instanceof LivingEntity living) {
                // Find what the player is looking at within 20 blocks
                Entity target = getLookedAtEntity(living, 20.0);
                
                if (target instanceof DragonBase dragon) {
                    builder.suggest(dragon.getStringUUID());
                }
            }
            return builder.buildFuture();
        }
        return Suggestions.empty();
    }
    
    /**
     * Basic entity raytrace helper
     */
    private Entity getLookedAtEntity(LivingEntity source, double range) {
        Vec3 eyePos = source.getEyePosition();
        Vec3 viewVec = source.getViewVector(1.0F);
        Vec3 endPos = eyePos.add(viewVec.scale(range));
        AABB searchBox = source.getBoundingBox().expandTowards(viewVec.scale(range)).inflate(1.0D);
        
        // Filter for dragons only
        EntityHitResult hitResult = ProjectileUtil.getEntityHitResult(
                source.level(), source, eyePos, endPos, searchBox,
                entity -> entity instanceof DragonBase
        );
        
        return hitResult != null ? hitResult.getEntity() : null;
    }
    
    public static DragonBase getDragon(CommandContext<CommandSourceStack> ctx, String arg) throws CommandSyntaxException {
        Entity entity = EntityArgument.getEntity(ctx, arg);
        if (entity instanceof DragonBase dragon) {
            return dragon;
        }
        // Throwing an error is much cleaner than returning null!
        throw NOT_A_DRAGON.create(entity.getName().getString());
    }
    
    public static List<DragonBase> getDragons(CommandContext<CommandSourceStack> ctx, String arg) throws CommandSyntaxException {
        Collection<? extends Entity> entity = EntityArgument.getEntities(ctx, arg);
        
        return entity.stream()
                .filter(e -> e instanceof DragonBase)
                .map(e -> (DragonBase) e)
                .toList();
    }
    
    @Override
    public Collection<String> getExamples() {
        return ArgumentType.super.getExamples();
    }
}
