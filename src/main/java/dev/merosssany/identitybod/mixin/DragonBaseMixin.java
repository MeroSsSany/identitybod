package dev.merosssany.identitybod.mixin;

import dev.merosssany.identitybod.MorphHandler;
import dev.merosssany.identitybod.PositionHelper;
import net.Gabou.identity2.api.IdentityApi;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(DragonBase.class)
public abstract class DragonBaseMixin extends Entity {
    
    public DragonBaseMixin(EntityType<?> p_19870_, Level p_19871_) {
        super(p_19870_, p_19871_);
    }
    
    @Redirect(
            method = "activateSecondaryAbility",
            at = @At(value = "INVOKE", target = "Lnet/magister/bookofdragons/entity/base/dragon/DragonBase;getAffectionPhase(Ljava/util/UUID;)I"),
            remap = false
    )
    private int identitybod$forceMaxBond(DragonBase instance, UUID playerUUID) {
        // Look up the player associated with this UUID
        Player player = instance.level().getPlayerByUUID(playerUUID);
        
        // If the player is currently morphed as this dragon, lie to the game and say we are best friends (Phase 5)
        if (player != null && IdentityApi.isMorphed(player) && IdentityApi.getCurrentMorph(player) == instance) {
            return 5;
        }
        
        // Otherwise, return the actual affection phase for wild dragons
        return instance.getAffectionPhase(playerUUID);
    }
}