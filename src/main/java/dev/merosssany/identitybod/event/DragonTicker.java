package dev.merosssany.identitybod.event;

import dev.merosssany.identitybod.MorphHandler;
import dev.merosssany.identitybod.PositionHelper;
import dev.merosssany.identitybod.data.State;
import dev.merosssany.identitybod.data.packet.AbilityHeldPacket;
import dev.merosssany.identitybod.data.packet.MovementPacket;
import dev.merosssany.identitybod.data.packet.StatePacket;
import dev.merosssany.identitybod.manager.ModNetwork;
import dev.merosssany.identitybod.mixin.DragonBaseAccessor;
import dev.merosssany.identitybod.mixin.DragonProjectileUserAccessor;
import dev.merosssany.identitybod.registry.Keybinds;
import net.Gabou.identity2.api.IdentityApi;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.magister.bookofdragons.entity.base.dragon.DragonBreathUser;
import net.magister.bookofdragons.entity.base.dragon.DragonHeadTrackingSystem;
import net.magister.bookofdragons.entity.base.dragon.DragonProjectileUser;
import net.magister.bookofdragons.entity.util.DragonState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = "identitybod", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class DragonTicker {
    private static final Map<UUID, DragonState> remoteStates = new HashMap<>();
    private static final Map<UUID, Integer> remoteIndices = new HashMap<>();
    private static final double ACCELERATION = 0.02; // How fast it gains speed
    private static final double DECELERATION = 0.05; // How fast it air-brakes (S)
    private static final double GLIDE_FRICTION = 0.005; // Natural speed loss over time
    private static final double MIN_FLIGHT_SPEED = 0;
    
    private static double MAX_FLY_SPEED = 1;
    private static int sitIndex;
    private static int prevSitIndex;
    private static boolean freelook;
    private static boolean liftOff;
    private static boolean prevHeld;
    private static State state = State.IDLE;
    private static DragonState prevState = DragonState.IDLE;
    private static float smoothedBodyYaw = 0;
    private static float smoothedHeadYaw = 0;
    private static float smoothedPitch = 0;
    private static double flightSpeed = 0.65f;
    private static double speedInput;
    private static double prevLookX, prevLookZ;
    
    public static void setRemoteState(UUID uuid, DragonState state, int index) {
        remoteStates.put(uuid, state);
        remoteIndices.put(uuid, index);
    }
    
    // Helper method for linear interpolation
    private static float lerp(float start, float end, float pct) {
        return start + pct * (end - start);
    }
    
    @SubscribeEvent
    public static void onFOVUpdate(ComputeFovModifierEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && MorphHandler.isDragon(mc.player)) {
            // This forces the FOV modifier to 1.0 (neutral)
            // regardless of how slow or fast the attributes say you are.
            event.setNewFovModifier(1.0f);
        }
    }
    
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            
            Minecraft mc = Minecraft.getInstance();
            ClientLevel level = mc.level;
            if (level == null) return;
            
            LocalPlayer lp = mc.player;
            handleKeybinds();
            
            for (AbstractClientPlayer player : level.players()) {
                if (IdentityApi.isMorphed(player) && IdentityApi.getCurrentMorph(player) instanceof DragonBase dragon) {
                    // 1. Manually tick the dragon
                    dragon.setSprinting(player.isSprinting());
                    dragon.tick();
                    
                    if (dragon instanceof DragonProjectileUser projectileUser) {
                        DragonProjectileUserAccessor accessor = (DragonProjectileUserAccessor) projectileUser;
                        
                        int ticksSinceFire = projectileUser.getTicksSinceLastFire();
                        if (ticksSinceFire < accessor.getFireCooldown()) {
                            projectileUser.setTicksSinceLastFire(ticksSinceFire + 1);
                        }
                        
                        int firingTicks = projectileUser.getFiringTicks();
                        if (firingTicks > 0) {
                            projectileUser.setFiringTicks(firingTicks - 1);
                        }
                    }
                    
                    syncRotations(player, dragon); // Move rotation logic to a helper for cleanliness
                    dragon.getWingTrailManager().tick();
                    MAX_FLY_SPEED = dragon.getAttributeValue(Attributes.FLYING_SPEED);
                    
                    boolean held = MorphHandler.getPrimaryAbilityKey().isDown();
                    if (dragon instanceof DragonProjectileUser projectileUser) {
                        projectileUser.handlePlayerChargingSystem(player);
                        projectileUser.setPlayerCharging(held && projectileUser.canFire());
                        
                    } else if (dragon instanceof DragonBreathUser breathUser) {
                        if (held && breathUser.canStartBreathing()) {
                            breathUser.setPlayerFiring(true);
                        } else if (!held) {
                            breathUser.setPlayerFiring(false);
                        }
                    }
                    
                    // 2. Flight & Takeoff Logic
                    boolean isOnGround = player.onGround();
                    
                    if (player == lp) {
                        Vec3 look = player.getLookAngle();
                        
                        if (dragon.getState() == DragonState.FLYING) {
                            Vec3 sideVec = look.cross(new Vec3(0, 1, 0)).normalize();
                            
                            // Calculate Sideways Speed (usually slower than forward flight)
                            double sideSpeed = 0.15;
                            float sideInput = lp.input.leftImpulse; // A is positive, D is negative
                            
                            // Update Rotation State for Animations
                            if (sideInput > 0.1) dragon.setRotationState(1); // Banking Left
                            else if (sideInput < -0.1) dragon.setRotationState(2); // Banking Right
                            else dragon.setRotationState(0);
                            
                            player.setDeltaMovement(
                                    (look.x * speedInput) + (sideVec.x * sideInput * sideSpeed),
                                    -0.06, // Gravity
                                    (look.z * speedInput) + (sideVec.z * sideInput * sideSpeed)
                            );
                            
                            player.setDeltaMovement(player.getDeltaMovement().scale(0.995));
                        } else if (!PositionHelper.isMoving(player)) {
                            dragon.setRoaring(Keybinds.ROAR.isDown());
                            
                        } else {
                            state = State.IDLE;
                        }
                        
                        if (isOnGround) {
                            liftOff = false;
                        }
                        
                        if (isOnGround && Keybinds.FLY.isDown()) {
                            dragon.setState(DragonState.FLYING);
                            
                            dragon.setXRot(-30.0F);
                            dragon.xRotO = -30.0F; // Previous tick rot to prevent snapping
                            dragon.getHeadTrackingSystem().tick();
                            
                            flightSpeed = MAX_FLY_SPEED;
                            Vec3 boost = new Vec3(look.x * flightSpeed, 0.6, look.z * flightSpeed);
                            speedInput = flightSpeed;
                            
                            player.setDeltaMovement(boost);
                            liftOff = true;
                        }
                        
                        if (!isOnGround && liftOff) {
                            dragon.setState(DragonState.FLYING);
                            dragon.setGoingUp(lp.input.jumping);
                            Vec3 currentV = player.getDeltaMovement();
                            float smoothFactor = 0.45f;
                            
                            if (lp.input.shiftKeyDown && lp.input.jumping) {
                                // HOVER LOGIC: Level out and slow down
                                dragon.setXRot(lerp(dragon.getXRot(), 0.0f, 0.2f));
                                flightSpeed = lerp((float) flightSpeed, (float) speedInput, 0.5f);
                                player.setDeltaMovement(currentV.x, lerp((float) currentV.y, 0.0f, smoothFactor), currentV.z);
                                
                            } else if (lp.input.shiftKeyDown) {
                                // DIVE: Look down and speed up
                                dragon.setXRot(lerp(dragon.getXRot(), 30.0f, 0.2f));
                                flightSpeed += 0.5f;
                                player.setDeltaMovement(currentV.x, lerp((float) currentV.y, -0.5f, smoothFactor), currentV.z);
                                
                            } else if (lp.input.jumping) {
                                // ASCEND: Look up and slow down (climbing is hard!)
                                dragon.setXRot(lerp(dragon.getXRot(), -30.0f, 0.2f));
                                flightSpeed -= 0.05f;
                                player.setDeltaMovement(currentV.x, lerp((float) currentV.y, 0.6f, smoothFactor), currentV.z);
                                
                            } else {
                                // NEUTRAL FLIGHT
                                dragon.setXRot(lerp(dragon.getXRot(), 0.0f, 0.1f));
                                
                                Vec3 currentMv = player.getDeltaMovement();
                                Vec3 targetMv = new Vec3(look.x * speedInput, -0.06, look.z * speedInput);

                                // Lerp the movement so it feels "heavy" and drifts slightly in turns
                                player.setDeltaMovement(
                                        lerp((float)currentMv.x, (float)targetMv.x, 0.1f),
                                        -0.06,
                                        lerp((float)currentMv.z, (float)targetMv.z, 0.1f)
                                );
                            }
                            
                            dragon.getHeadTrackingSystem().tick();
                        } else {
                            // Reset when on ground and not holding jump
                            updateMovementState(player, dragon);
                        }
                        
                        prevLookX = look.x;
                        prevLookZ = look.z;
                        
                        if (PositionHelper.isMoving(player)) {
                            ModNetwork.sendToServer(new MovementPacket(player.getDeltaMovement()));
                        }
                        
                        DragonState currentState = dragon.getState();
                        if (prevState != currentState || prevSitIndex != sitIndex) {
                            ModNetwork.sendToServer(new StatePacket(currentState, sitIndex));
                            dragon.getEntityData().set(DragonBaseAccessor.getSitAnimIndexAccessor(), sitIndex);
                        }
                        
                        prevState = currentState;
                        prevSitIndex = sitIndex;
                        
                    } else {
                        // Simple state syncing for other players
                        DragonState remote = remoteStates.get(player.getUUID());
                        int remoteIndex = remoteIndices.getOrDefault(player.getUUID(), 0);
                        
                        if (remote != null) {
                            dragon.setState(remote);
                            setAnimationIndex(dragon, remote, remoteIndex);
                        } else {
                            updateMovementState(player, dragon);
                        }
                        
                        dragon.setXRot(player.getXRot());
                        dragon.xRotO = player.xRotO;
                        
                        dragon.getHeadTrackingSystem().tick();
                    }
                }
            }
        }
    }
    
    private static void setAnimationIndex(DragonBase dragon, DragonState remote, int remoteIndex) {
        switch (remote) {
            case SITTING -> dragon.getEntityData().set(DragonBaseAccessor.getSitAnimIndexAccessor(), remoteIndex);
        }
    }
    
    private static @NotNull Vec3 getTargetMovement(Vec3 look) {
        Vec3 targetMovement;
        
        if (freelook) {
            targetMovement = new Vec3(
                    prevLookX * flightSpeed,
                    -0.0005,
                    prevLookZ * flightSpeed
            );
            
        } else {
            targetMovement = new Vec3(
                    look.x * flightSpeed,
                    -0.0005,
                    look.z * flightSpeed
            );
        }
        return targetMovement;
    }
    
    private static void handleKeybinds() {
        while (Keybinds.FREE_LOOK.consumeClick()) {
            freelook = !freelook;
        }
        
        while (Keybinds.ROAR.consumeClick()) {
            state = State.ROAR;
        }
        
        while (Keybinds.SIT.consumeClick()) {
            if (state == State.SITTING) {
                sitIndex = (sitIndex + 1) % 2; // toggle between 0 and 1
            } else {
                sitIndex = 0;
            }
            state = State.SITTING;
        }
        
        while (Keybinds.SLEEP.consumeClick()) {
            state = State.SLEEPING;
        }
        
        LocalPlayer lp = Minecraft.getInstance().player;
        if (lp != null) {
            float moveForward = lp.input.forwardImpulse;
            
            boolean isTryingToMove =
                    lp.input.up ||
                            lp.input.down ||
                            lp.input.left ||
                            lp.input.right;
            
            DragonBase identity = MorphHandler.getDragonIdentity(lp);
            if (isTryingToMove && MorphHandler.isDragon(lp) && lp.onGround()) {
                identity.setState(DragonState.WALKING);
            }
            
            if (moveForward > 0) {
                // Pressing W: ACCELERATE
                speedInput = Math.min(speedInput + ACCELERATION, MAX_FLY_SPEED);
                
            } else if (moveForward < 0) {
                // Pressing S: AIR-BRAKE (Fast Deceleration)
                speedInput = Math.max(speedInput - DECELERATION, MIN_FLIGHT_SPEED);
                
            } else {
                // NO INPUT: Slow Glide (Natural friction)
                // This makes it feel like the dragon is drifting
                if (speedInput > MIN_FLIGHT_SPEED) {
                    speedInput -= GLIDE_FRICTION;
                }
            }
            flightSpeed = speedInput;
        }
        
        if (MorphHandler.isDragon(lp)) {
            boolean down = MorphHandler.getPrimaryAbilityKey().isDown();
            if (down != prevHeld) {
                ModNetwork.sendToServer(new AbilityHeldPacket(down));
                prevHeld = down;
            }
        }
    }
    
    // Helper to keep the main loop readable
    private static void updateMovementState(Player player, DragonBase dragon) {
        if (PositionHelper.isMoving(player) || player.isSprinting()) {
            dragon.setState(DragonState.WALKING);
            
        } else {
            if (player == Minecraft.getInstance().player) {
                DragonState s = state.equivalent;
                
                if (s != null) {
                    dragon.setState(s);
                }
                
            } else {
                dragon.setState(DragonState.IDLE);
            }
        }
    }
    
    private static void syncRotations(Player player, DragonBase dragon) {
        float lerpFactor = 0.15F;
        
        // 1. Calculate Yaw Delta (Turning Speed)
        // We compare current player yaw to the dragon's current head yaw
        float yawDelta = player.getYRot() - dragon.yHeadRot;
        
        // Normalize the delta to handle the 360 to 0 degree snap
        yawDelta = Mth.wrapDegrees(yawDelta);
        
        // 2. Apply Auto-Banking based on Look direction
        if (dragon.getState() == DragonState.FLYING) {
            float bankingThreshold = 1.5f; // Sensitivity: how fast you must move mouse to tilt wings
            
            if (yawDelta > bankingThreshold) {
                dragon.setRotationState(1); // Visual lean left
            } else if (yawDelta < -bankingThreshold) {
                dragon.setRotationState(2); // Visual lean right
            } else {
                dragon.setRotationState(0); // Level flight
            }
        } else {
            dragon.setRotationState(0);
        }
        
        // 3. Existing Rotation Syncing
        dragon.yRotO = dragon.getYRot();
        dragon.xRotO = dragon.getXRot();
        dragon.yHeadRotO = dragon.yHeadRot;
        
        // Smooth the Body/Head to follow the player
        smoothedBodyYaw = lerp(smoothedBodyYaw, player.yBodyRot, lerpFactor);
        dragon.yBodyRot = smoothedBodyYaw;
        dragon.setYRot(smoothedBodyYaw);
        
        smoothedHeadYaw = lerp(smoothedHeadYaw, player.yHeadRot, lerpFactor);
        dragon.yHeadRot = smoothedHeadYaw;
        
        smoothedPitch = lerp(smoothedPitch, player.getXRot(), lerpFactor);
        dragon.setXRot(smoothedPitch);
        
        // Update the BoD Head Tracking
        Vec3 lookTarget = player.getEyePosition().add(player.getLookAngle().scale(20.0));
        dragon.getHeadTrackingSystem().lookAt(lookTarget, DragonHeadTrackingSystem.LookPriority.PLAYER_CURSOR);
        dragon.getHeadTrackingSystem().tick();
    }
}