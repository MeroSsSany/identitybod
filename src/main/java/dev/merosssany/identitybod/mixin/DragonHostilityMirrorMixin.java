package dev.merosssany.identitybod.mixin;

import dev.merosssany.identitybod.MorphHandler;
import net.magister.bookofdragons.entity.util.DragonHostilitySystem;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = DragonHostilitySystem.class, remap = false)
public abstract class DragonHostilityMirrorMixin {

    @Shadow @Final private DragonBase dragon;

    /**
     * Stops the dragon from scanning for the player who IS the dragon.
     */
    @Inject(method = "detectAndBuildHostility", at = @At("HEAD"), cancellable = true)
    private void identitybod$stopSelfScanning(CallbackInfo ci) {
        // If this dragon is currently being used as a morph,
        // we stop the automated hostility builder.
        if (MorphHandler.isMorph(dragon)) {
            ci.cancel();
        }
    }

    /**
     * Ensures that even if hostility is added manually (e.g. by a stray hit),
     * it doesn't apply if the player is the one morphed as this dragon.
     */
    @Inject(method = "addHostility", at = @At("HEAD"), cancellable = true)
    private void identitybod$cancelInternalConflict(Player player, int points, CallbackInfo ci) {
        if (MorphHandler.isMorph(dragon) || MorphHandler.isDragon(player)) {
            ci.cancel();
        }
    }

    /**
     * Prevents the dragon from playing 'Cautious' or 'Threatened' animations
     * based on its own existence.
     */
    @Inject(method = "shouldThreaten", at = @At("HEAD"), cancellable = true)
    private void identitybod$neverThreatenSelf(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (MorphHandler.isMorph(dragon) || MorphHandler.isDragon(player)) {
            cir.setReturnValue(false);
        }
    }
}