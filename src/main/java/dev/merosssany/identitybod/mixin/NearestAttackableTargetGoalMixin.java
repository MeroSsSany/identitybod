package dev.merosssany.identitybod.mixin;

import net.Gabou.identity2.api.IdentityApi;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NearestAttackableTargetGoal.class)
public abstract class NearestAttackableTargetGoalMixin {

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void identitybod$skipDragonMorph(CallbackInfoReturnable<Boolean> cir) {
        Mob mob = ((TargetGoalAccessor) this).getMob();
        LivingEntity target = mob.getTarget();
        
        if (target instanceof Player player
                && IdentityApi.isMorphed(player)
                && IdentityApi.getCurrentMorph(player) instanceof DragonBase) {
            
            // Allow retaliation — mob was hurt by this player
            if (mob.getLastHurtByMob() == player) return;
            cir.setReturnValue(false);
        }
    }
}