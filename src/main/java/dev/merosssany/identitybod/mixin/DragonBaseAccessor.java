package dev.merosssany.identitybod.mixin;

import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.network.syncher.EntityDataAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(DragonBase.class)
public interface DragonBaseAccessor {
    
    @Accessor("DATA_SIT_ANIM_INDEX")
    static EntityDataAccessor<Integer> getSitAnimIndexAccessor() {
        throw new AssertionError();
    }
}