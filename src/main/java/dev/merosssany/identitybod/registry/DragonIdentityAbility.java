package dev.merosssany.identitybod.registry;

import dev.merosssany.identitybod.MorphHandler;
import dev.merosssany.identitybod.mixin.DragonBreathUserAccessor;
import dev.merosssany.identitybod.mixin.DragonProjectileUserAccessor;
import net.Gabou.identity2.api.IdentityApi;
import net.Gabou.identity2.api.ability.BuiltinIdentityAbility;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.magister.bookofdragons.entity.base.dragon.DragonBreathUser;
import net.magister.bookofdragons.entity.base.dragon.DragonProjectileUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class DragonIdentityAbility implements BuiltinIdentityAbility {
    
    @Override
    public void passiveTick(Entity entity, boolean used) {
        if (!(entity instanceof Player player)) return;
        Entity morph = IdentityApi.getCurrentMorph(player);
        if (!(morph instanceof DragonBase dragon)) return;
        
        boolean held = MorphHandler.isAbilityHeld(player.getUUID());
        dragon.tickCount = player.tickCount;
        dragon.tick();
        
        if (dragon instanceof DragonProjectileUser projectileUser) {
            // Handle Projectile Logic
            projectileUser.setPlayerCharging(held && projectileUser.canFire());
            projectileUser.handlePlayerChargingSystem(player);
            
            // Manual ticking for projectile cooldowns since the entity is hidden
            DragonProjectileUserAccessor accessor = (DragonProjectileUserAccessor) projectileUser;
            int ticksSinceFire = projectileUser.getTicksSinceLastFire();
            if (ticksSinceFire < accessor.getFireCooldown()) {
                projectileUser.setTicksSinceLastFire(ticksSinceFire + 1);
            }
            int firingTicks = projectileUser.getFiringTicks();
            if (firingTicks > 0) {
                projectileUser.setFiringTicks(firingTicks - 1);
            }
            
        } else if (dragon instanceof DragonBreathUser breathUser) {
            DragonBreathUserAccessor accessor = (DragonBreathUserAccessor) breathUser;
            
            if (held) {
                // 1. RECHARGE FUEL IF NEEDED (Safety check)
                if (breathUser.getCurrentFuel() < 100) {
                    breathUser.setCurrentFuel(breathUser.getCurrentFuel() + 10);
                }
                
                // 2. MANUAL WINDUP
                if (!breathUser.isBreathing()) {
                    int currentWindup = breathUser.getWindupTicks();
                    
                    // If we aren't winding up yet, start it
                    if (currentWindup <= 0) {
                        breathUser.setWindupTicks(breathUser.getWindupDuration());
                    } else {
                        // Manually count down the windup
                        breathUser.setWindupTicks(currentWindup - 1);
                        System.out.println(currentWindup - 1);
                        
                        // When charge hits zero, flip to breathing
                        if (currentWindup - 1 <= 0) {
                            breathUser.setBreathing(true);
                            accessor.setContinuousBreathTicks(0); // Reset duration
                            System.out.println("!!! DRAGON BREATH STARTED !!!");
                        }
                    }
                }
                
                // 3. FIRING LOGIC
                if (breathUser.isBreathing()) {
                    // Check fuel and max duration
                    if (breathUser.getCurrentFuel() > 0 && accessor.getContinuousBreathTicks() < breathUser.getMaxBreathDuration()) {
                        
                        // Spawn projectile based on Fire Rate
                        if (player.tickCount % breathUser.getFireRate() == 0) {
                            dragon.setPos(player.getX(), player.getEyeY() - 0.2, player.getZ());
                            dragon.setXRot(player.getXRot());
                            dragon.setYRot(player.getYRot());
                            dragon.setYHeadRot(player.getYRot());
                            
                            breathUser.createBreathProjectile();
                            System.out.println("Spawning at: " + dragon.position());
                        }
                        
                        // Consume fuel and increment duration
                        breathUser.setCurrentFuel(breathUser.getCurrentFuel() - 1);
                        accessor.setContinuousBreathTicks(accessor.getContinuousBreathTicks() + 1);
                    } else {
                        // Ran out of fuel or time
                        breathUser.stopBreathing();
                    }
                }
            } else {
                // 4. RESET ON RELEASE
                if (breathUser.isBreathing() || breathUser.getWindupTicks() > 0) {
                    breathUser.stopBreathing();
                    breathUser.setWindupTicks(0);
                }
            }
        }
    }
    
    @Override
    public void executeSecondary(Entity player) {
        if (IdentityApi.getCurrentMorph(player) instanceof DragonBase dragon) {
            dragon.activateSecondaryAbility((Player) player);
        }
    }
}