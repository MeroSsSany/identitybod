package dev.merosssany.identitybod.mixin;

import dev.merosssany.identitybod.MorphHandler;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.magister.bookofdragons.entity.custom.projectile.UnifiedProjectile;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(UnifiedProjectile.class)
public class UnifiedProjectileMixin {
    
    @Redirect(
            method = "explode",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/magister/bookofdragons/entity/base/dragon/DragonBase;isFriendlyFire(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)Z"
            ),
            remap = false
    )
    private boolean identitybod$handleIdentityFriendlyFire(Entity shooter, Entity target) {
        if (shooter instanceof DragonBase dragon && MorphHandler.isMorph(dragon)) {
            Player player = (Player) MorphHandler.getPlayerFromMorph(dragon);
            
            if (player != null) {
                // SELF PROTECTION: Only return true (skip) if the target is the Player themselves
                return target.equals(player);
            }
        }
        
        // Default behavior for real NPCs
        return DragonBase.isFriendlyFire(shooter, target);
    }
}