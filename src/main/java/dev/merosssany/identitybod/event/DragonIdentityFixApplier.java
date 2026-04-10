package dev.merosssany.identitybod.event;

import dev.merosssany.identitybod.MorphHandler;
import dev.merosssany.identitybod.PositionHelper;
import dev.merosssany.identitybod.data.packet.AgeUpdatePacket;
import dev.merosssany.identitybod.data.packet.NBTSyncPacket;
import dev.merosssany.identitybod.manager.ModNetwork;
import net.Gabou.identity2.api.IdentityApi;
import net.Gabou.identity2.util.EntityAccessor;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = "identitybod", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class DragonIdentityFixApplier {
    private static final Map<UUID, String> lastMorphId = new ConcurrentHashMap<>();
    private static final String PREV_SPEED = "identitybod_prev_speed";
    private static final String DRAGON_STAGE = "identitybod_dragon_stage";
    
    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        
        if (MorphHandler.isDragon(player)) updateFromNBT(IdentityApi.getCurrentMorph(player), player);
    }
    
    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) { // Changed from Attack to Hurt
        if (event.getEntity() instanceof Player player) {
            Entity morph = IdentityApi.getCurrentMorph(player);
            if (morph instanceof DragonBase dragon && dragon.fireImmune()) {
                if (event.getSource().is(DamageTypeTags.IS_FIRE)) {
                    event.setCanceled(true);
                    player.clearFire();
                    player.setRemainingFireTicks(0);
                }
            }
        }
    }
    
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof DragonBase dragon && MorphHandler.isMorph(dragon)) {
            
            // 1. Get the real player from the morph
            Player player = (Player) MorphHandler.getPlayerFromMorph(dragon);
            
            if (player != null) {
                // 2. Check the PLAYER'S last hurt mob
                LivingEntity playerLastTarget = player.getLastHurtMob();
                
                if (playerLastTarget != event.getEntity()) {
                    event.setCanceled(true);
                }
            }
        }
    }
    
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            Player player = event.player;
            UUID uuid = player.getUUID();
            
            // If not morphed, we use "none"
            String currentId = "none";
            Entity morph = IdentityApi.getCurrentMorph(player);
            if (morph != null) {
                // This gets the registered name of the morph (e.g., "bookofdragons:nightfury")
                currentId = morph.getType().getDescriptionId();
            }
            
            String previousId = lastMorphId.getOrDefault(uuid, "none");
            
            if (!currentId.equals(previousId)) {
                // --- MORPH CHANGED ---
                System.out.println("Morph changed from " + previousId + " to " + currentId);
                
                MorphHandler.clear(uuid);
                PositionHelper.cleanup(uuid);
                MorphHandler.setAbilityHeld(uuid, false);
                
                lastMorphId.put(uuid, currentId);
                
                // Handle new dragon data if applicable
                updateFromNBT(morph, player);
            }
            
            PositionHelper.update(player);
            
            if (IdentityApi.isMorphed(player)) {
                if (morph instanceof DragonBase dragon) {
                    dragon.tickCount = player.tickCount;
                    dragon.setLastHurtMob(player.getLastHurtMob());
                    dragon.setLastHurtByMob(player.getLastHurtByMob());
                    
                    if (dragon.fireImmune() && player.isOnFire()) {
                        player.clearFire();
                        player.setRemainingFireTicks(0);
                    }
                    
                    int currentStage = dragon.getGrowthStage();
                    if (dragon.getGrowthStage() != MorphHandler.getStage(uuid)) {
                        dragon.refreshDimensions();
                        
                        EntityDimensions dims = dragon.getDimensions(Pose.STANDING);
                        
                        CompoundTag customData = ((EntityAccessor) player).getCustomData();
                        customData.putDouble("width_override", dims.width);
                        customData.putDouble("height_override", dims.height);
                        customData.putInt(DRAGON_STAGE, currentStage);
                        
                        player.refreshDimensions();
                        MorphHandler.setStage(uuid, currentStage);
                        
                        if (!player.level().isClientSide()) {
                            updateFromNBT(dragon, player);
                        }
                    }
                    
                    syncAttributes(dragon, player);
                }
            }
        }
    }
    
    private static void syncAttributes(DragonBase dragon, Player player) {
        double dragonWalkSpeed = dragon.getAttributeValue(Attributes.MOVEMENT_SPEED);
        float dragonSprintMod = (float) dragon.getDragonClass().getSprintModifier();
        
        double targetSpeed;
        
        if (player.isSprinting()) {
            targetSpeed = (dragonWalkSpeed * dragonSprintMod) / 1.302f;
        } else {
            targetSpeed = dragonWalkSpeed;
        }
        
        if (dragon.getGrowthStage() == 0) {
            targetSpeed *= 0.4f;
        }
        
        var speedAttr = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null && Math.abs(speedAttr.getBaseValue() - targetSpeed) > 0.0001) {
            if (!((EntityAccessor) player).getCustomData().contains(PREV_SPEED)) {
                ((EntityAccessor) player).getCustomData().putDouble(PREV_SPEED, speedAttr.getBaseValue());
            }
            speedAttr.setBaseValue(targetSpeed);
        }
    }
    
    public static void updateFromNBT(Entity currentMorph, Player player) {
        if (currentMorph instanceof DragonBase dragon && !player.level().isClientSide()) {
            CompoundTag data = ((EntityAccessor) player).getCustomData();
            if (data.contains(DRAGON_STAGE)) {
                int stage = data.getInt(DRAGON_STAGE);
                dragon.setGrowthStage(stage);
                ModNetwork.sendToAllPlayers(new AgeUpdatePacket(stage, player.getUUID()));
            }
            
            CompoundTag dragonTag = ((EntityAccessor) dragon).getCustomData();
            ModNetwork.sendToAllPlayers(new NBTSyncPacket(dragonTag, player.getUUID()));
        } else {
            CompoundTag data = ((EntityAccessor) player).getCustomData();
            double original = data.getDouble(PREV_SPEED);
            if (original > 0) {
                player.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(original);
                data.remove(PREV_SPEED);
                
            } else {
                player.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.1); // Default MC speed
            }
        }
    }
}