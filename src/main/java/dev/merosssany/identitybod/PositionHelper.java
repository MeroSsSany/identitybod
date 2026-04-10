package dev.merosssany.identitybod;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PositionHelper {
    private static final Map<UUID, Vec3> lastPos = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> movingState = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> lastUpdateTick = new ConcurrentHashMap<>();
    
    public static void update(Player player) {
        long currentTick = player.level().getGameTime();
        UUID uuid = player.getUUID();
        
        if (lastUpdateTick.getOrDefault(uuid, -1L) == currentTick) return;
        lastUpdateTick.put(uuid, currentTick);
        
        Vec3 velocity = player.getDeltaMovement();
        double horizontalSpeedSq = velocity.x * velocity.x + velocity.z * velocity.z;
        boolean isMoving = horizontalSpeedSq > 0.0001;
        movingState.put(uuid, isMoving);
    }
    
    public static boolean isMoving(Player player) {
        return movingState.getOrDefault(player.getUUID(), false);
    }
    
    // Call this when a player leaves to keep memory clean
    public static void cleanup(UUID uuid) {
        lastPos.remove(uuid);
        movingState.remove(uuid);
    }
}