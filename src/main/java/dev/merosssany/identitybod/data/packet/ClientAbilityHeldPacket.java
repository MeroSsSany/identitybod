package dev.merosssany.identitybod.data.packet;

import dev.merosssany.identitybod.MorphHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class ClientAbilityHeldPacket {
    private final boolean held;
    private final UUID player;

    public ClientAbilityHeldPacket(boolean held, UUID player) {
        this.held = held;
        this.player = player;
    }
    
    public ClientAbilityHeldPacket(FriendlyByteBuf buf) {
        this.held = buf.readBoolean();
        player = buf.readUUID();
    }
    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(held);
        buf.writeUUID(player);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().setPacketHandled(true);
        ctx.get().enqueueWork(() -> MorphHandler.setAbilityHeld(player, held)); // uses the same map that the sever has
    }
}