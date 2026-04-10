package dev.merosssany.identitybod.data.packet;

import dev.merosssany.identitybod.manager.AntiCheat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class MovementPacket {
    private final double x, y, z;
    
    // Constructor for creating the packet to SEND
    public MovementPacket(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }
    
    // Constructor for READING the packet on the server
    public MovementPacket(FriendlyByteBuf byteBuf) {
        this.x = byteBuf.readDouble();
        this.y = byteBuf.readDouble();
        this.z = byteBuf.readDouble();
    }
    
    public MovementPacket(Vec3 vec3) {
        this(vec3.x, vec3.y, vec3.z);
    }
    
    public void encode(FriendlyByteBuf byteBuf) {
        byteBuf.writeDouble(x);
        byteBuf.writeDouble(y);
        byteBuf.writeDouble(z);
    }
    
    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.setPacketHandled(true); // Always tell Forge we handled it
        
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            
            Vec3 requestedVelocity = new Vec3(x, y, z);
            
            // 1. SECURITY: Run through your new AntiCheat
            // We use the 'checkVelocityViolation' we just wrote.
            if (AntiCheat.get().checkVelocityViolation(requestedVelocity, player)) {
                // Potential speed hack or desync detected.
                // We can either ignore it, or force a 'Stop'
                player.setDeltaMovement(Vec3.ZERO);
                player.hurtMarked = true; // Forces a position sync back to client
                return;
            }
            
            player.setDeltaMovement(requestedVelocity);
            player.hurtMarked = true;
        });
    }
}