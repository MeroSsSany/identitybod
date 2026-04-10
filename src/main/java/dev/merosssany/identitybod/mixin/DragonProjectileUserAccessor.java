package dev.merosssany.identitybod.mixin;

import net.magister.bookofdragons.entity.base.dragon.DragonProjectileUser;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(DragonProjectileUser.class)
public interface DragonProjectileUserAccessor {
    
    @Accessor("fireCooldown")
    int getFireCooldown();
    
    @Invoker("playerFireProjectile")
    void invokePlayerFireProjectile();
}