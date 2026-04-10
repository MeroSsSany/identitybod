package dev.merosssany.identitybod;

import net.Gabou.identity2.Identity2Client;
import net.Gabou.identity2.api.IdentityApi;
import net.Gabou.identity2.util.EntityAccessor;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MorphHandler {
    private static final Map<UUID, Boolean> abilityHeld = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> stages = new ConcurrentHashMap<>();
    private static KeyMapping primaryKey;
    
    public static void setAbilityHeld(UUID uuid, boolean held) {
        abilityHeld.put(uuid, held);
        System.out.println("Updated "+uuid+" to "+held);
    }
    
    public static boolean isAbilityHeld(UUID uuid) {
        return abilityHeld.getOrDefault(uuid, false);
    }
    
    public static String debugAbilityHeld() {
        return abilityHeld.toString();
    }
    
    public static boolean isDragon(Player player) {
        return IdentityApi.getCurrentMorph(player) instanceof DragonBase;
    }
    
    public static DragonBase getDragonIdentity(Player player) {
        if (player == null) return null;
        
        Entity identity = IdentityApi.getCurrentMorph(player);
        if (identity instanceof DragonBase dragon) {
            return dragon;
        }
        
        return null;
    }
    
    public static int getStage(UUID player) {
        return stages.getOrDefault(player, 0);
    }
    
    public static void setStage(UUID player, int stage) {
        stages.put(player, stage);
    }
    
    public static KeyMapping getPrimaryAbilityKey() {
        if (primaryKey == null) {
            try {
                Field field = Identity2Client.class.getDeclaredField("primaryAbilityKeyBinding");
                field.setAccessible(true);
                primaryKey = (KeyMapping) field.get(null);
                
            } catch (Exception e) {
                return null;
            }
        }
        return primaryKey;
    }
    
    public static void clear(UUID uuid) {
//        abilityHeld.remove(uuid)
        stages.remove(uuid);
    }
    
    public static boolean isMorph(Entity dragon) {
        return ((EntityAccessor) dragon).getIdentityOwner() != null;
    }
    
    public static Entity getPlayerFromMorph(Entity entity) {
        return ((EntityAccessor) entity).getIdentityOwner();
    }
}
