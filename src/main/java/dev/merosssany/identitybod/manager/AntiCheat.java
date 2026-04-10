package dev.merosssany.identitybod.manager;

import net.Gabou.identity2.api.IdentityApi;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class AntiCheat {
    private static final float DRAGON_SPEED_BUFFER = 2.0f;  // Extra buffer for high-speed flight jitter
    private final int playerViewDistance;
    private static final AntiCheat instance;
    
    static {
        instance = new AntiCheat(15);
    }
    
    public static AntiCheat get() {
        return instance;
    }
    
    public AntiCheat(int playerViewDistance) {
        this.playerViewDistance = playerViewDistance;
    }
    
    public boolean shouldSendRequestedChunk(int requestX, int requestZ, Vector3f playerPosition) {
        int playerChunkX = (int) Math.floor(playerPosition.x / 16);
        int playerChunkZ = (int) Math.floor(playerPosition.z / 16);
        
        int diffX = Math.abs(requestX - playerChunkX);
        int diffZ = Math.abs(requestZ - playerChunkZ);
        
        // Manhattan distance check against view distance
        return diffX <= playerViewDistance && diffZ <= playerViewDistance;
    }
    
    public boolean isAcceptablePosition(double x, double y, double z, Player player) {
        Vec3 original = player.position();
        
        double dx = x - original.x;
        double dy = y - original.y;
        double dz = z - original.z;
        double distanceSq = dx * dx + dy * dy + dz * dz;
        
        // Adjust the speed limit based on whether the player is currently a dragon
        float maxAllowedDistanceSq = getMaxAllowedDistanceSq(player);
        
        // If distance moved in one tick is greater than our max speed + buffer
        return !(distanceSq > maxAllowedDistanceSq);
    }
    
    private float getMaxAllowedDistanceSq(Player player) {
        float baseSpeed = player.getSpeed();
        
        // --- MORPH AWARENESS ---
        // If the player is a dragon, we need to allow for much higher movement speeds
        if (IdentityApi.isMorphed(player) && IdentityApi.getCurrentMorph(player) instanceof DragonBase) {
            // We use a higher base speed for dragons (Dive speed can reach 1.5+)
            baseSpeed = 1.6f;
        }
        
        float maxSpeedWithBuffer = baseSpeed + DRAGON_SPEED_BUFFER;
        
        // Convert speed (per second) to distance (per tick: 1/20th of a second)
        // Note: Minecraft uses ~0.05 for tick delta, your 0.016 is closer to 60fps frame delta.
        // For a server-side check, 0.05 is more accurate.
        float maxAllowedDistance = maxSpeedWithBuffer * 0.05f;
        
        return maxAllowedDistance * maxAllowedDistance;
    }
    
    // Modern replacement for isAcceptableVelocity
    public boolean checkVelocityViolation(Vec3 velocity, Player player) {
        if (true) return false; // TODO: Currently, this is WIP. I will revise the code later
        
        double speedSq = velocity.lengthSqr();
        
        float limit = 2.0f; // Default player limit
        if (IdentityApi.isMorphed(player) && IdentityApi.getCurrentMorph(player) instanceof DragonBase) {
            limit = 5.0f; // Allow dragons higher burst velocity (explosions, wind, dives)
        }
        
        return speedSq < (limit * limit);
    }
}