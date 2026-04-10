package dev.merosssany.identitybod.data.packet;

import dev.merosssany.identitybod.MorphHandler;
import dev.merosssany.identitybod.event.DragonTicker;
import net.magister.bookofdragons.entity.util.DragonState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class StateBroadcastPacket {
    private final DragonState state;
    private final UUID uuid;
    private final int index;
    
    public StateBroadcastPacket(DragonState state, int index, UUID uuid) {
        this.state = state;
        this.uuid = uuid;
        this.index = index;
    }
    
    public StateBroadcastPacket(FriendlyByteBuf byteBuf) {
        this.state = byteBuf.readEnum(DragonState.class);
        this.uuid = byteBuf.readUUID();
        this.index = byteBuf.readInt();
    }
    
    public void encode(FriendlyByteBuf byteBuf) {
        byteBuf.writeEnum(this.state);
        byteBuf.writeUUID(this.uuid);
        byteBuf.writeInt(this.index);
    }
    
    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.setPacketHandled(true); // Tell Forge the packet is done
        
        context.enqueueWork(() -> {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) return;
            
            Player player = level.getPlayerByUUID(this.uuid);
            
            if (player != null && MorphHandler.isDragon(player)) {
                DragonTicker.setRemoteState(this.uuid, this.state, index);
            }
        });
    }
}