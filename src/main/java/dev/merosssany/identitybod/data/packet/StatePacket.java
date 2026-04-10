package dev.merosssany.identitybod.data.packet;

import dev.merosssany.identitybod.MorphHandler;
import dev.merosssany.identitybod.manager.ModNetwork;
import net.magister.bookofdragons.entity.util.DragonState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class StatePacket {
    private final DragonState state;
    private final int index;
    
    public StatePacket(FriendlyByteBuf byteBuf) {
        state = byteBuf.readEnum(DragonState.class);
        index = byteBuf.readInt();
    }
    
    public StatePacket(DragonState state, int index) {
        this.state = state;
        this.index = index;
    }
    
    public void encode(FriendlyByteBuf byteBuf) {
        byteBuf.writeEnum(state);
        byteBuf.writeInt(index);
    }
    
    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.setPacketHandled(true);
        
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            
            if (player != null) {
                if (!MorphHandler.isDragon(player)) return;
                ModNetwork.sendToAllPlayers(new StateBroadcastPacket(state, index, player.getUUID()));
                
                if (state == DragonState.FLYING) {
                    player.fallDistance = 0;
                }
                
            } else System.out.println("CANNOT SYNC.");
        });
    }
}
