package dev.merosssany.identitybod.data.packet;

import dev.merosssany.identitybod.MorphHandler;
import dev.merosssany.identitybod.manager.ModNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class AbilityHeldPacket {
    private final boolean held;

    public AbilityHeldPacket(boolean held) { this.held = held; }
    public AbilityHeldPacket(FriendlyByteBuf buf) { this.held = buf.readBoolean(); }
    public void encode(FriendlyByteBuf buf) { buf.writeBoolean(held); }
    
    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().setPacketHandled(true);
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            
            MorphHandler.setAbilityHeld(player.getUUID(), held);
            
            ModNetwork.sendToAllPlayers(new ClientAbilityHeldPacket(held, player.getUUID()));
        });
    }
}