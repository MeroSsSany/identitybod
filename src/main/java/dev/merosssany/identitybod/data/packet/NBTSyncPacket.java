package dev.merosssany.identitybod.data.packet;

import dev.merosssany.identitybod.MorphHandler;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class NBTSyncPacket {
    private final CompoundTag nbt;
    private final UUID plr;
    
    public NBTSyncPacket(CompoundTag nbt, UUID plr) {
        this.nbt = nbt;
        this.plr = plr;
    }
    
    public NBTSyncPacket(FriendlyByteBuf byteBuf) {
        plr = byteBuf.readUUID();
        nbt = byteBuf.readNbt();
    }
    
    public void encode(FriendlyByteBuf byteBuf) {
        byteBuf.writeUUID(plr);
        byteBuf.writeNbt(nbt);
    }
    
    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.setPacketHandled(true);
        context.enqueueWork(() -> {
            ClientLevel level = Minecraft.getInstance().level;
            
            if (level != null) {
                Player player = level.getPlayerByUUID(plr);
                
                if (MorphHandler.isDragon(player)) {
                    DragonBase identity = MorphHandler.getDragonIdentity(player);
                    
                    identity.load(nbt);
                    identity.refreshDimensions();
                    player.refreshDimensions();
                }
            }
        });
    }
}
