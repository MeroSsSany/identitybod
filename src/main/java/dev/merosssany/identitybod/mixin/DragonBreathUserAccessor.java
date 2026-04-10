package dev.merosssany.identitybod.mixin;

import net.magister.bookofdragons.entity.base.dragon.DragonBreathUser;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(DragonBreathUser.class)
public interface DragonBreathUserAccessor {
    
    @Accessor("continuousBreathTicks")
    int getContinuousBreathTicks();
    
    @Accessor("continuousBreathTicks")
    void setContinuousBreathTicks(int ticks);
}