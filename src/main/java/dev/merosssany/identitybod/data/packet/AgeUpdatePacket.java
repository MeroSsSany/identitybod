package dev.merosssany.identitybod.data.packet;

import dev.merosssany.identitybod.MorphHandler;
import net.Gabou.identity2.util.EntityAccessor;
import net.magister.bookofdragons.entity.base.dragon.DragonBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class AgeUpdatePacket {
    private final int age;
    private final UUID uuid;
    
    public AgeUpdatePacket(int age, UUID uuid) {
        this.age = age;
        this.uuid = uuid;
    }
    
    public AgeUpdatePacket(FriendlyByteBuf byteBuf) {
        uuid = byteBuf.readUUID();
        age = byteBuf.readInt();
    }
    
    public void encode(FriendlyByteBuf byteBuf) {
        byteBuf.writeUUID(uuid);
        byteBuf.writeInt(age);
    }
    
    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.setPacketHandled(true);
        
        context.enqueueWork(() -> {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) return;
            
            Player player = level.getPlayerByUUID(uuid);
            if (player == null) return;
            
            if (MorphHandler.isDragon(player)) {
                DragonBase dragon = MorphHandler.getDragonIdentity(player);
                if (dragon == null) return;
                dragon.setGrowthStage(age);
                
                EntityDimensions dims = dragon.getDimensions(Pose.STANDING);
                
                CompoundTag customData = ((EntityAccessor) player).getCustomData();
                customData.putDouble("width_override", dims.width);
                customData.putDouble("height_override", dims.height);
                
                player.refreshDimensions();
            }
        });
    }
}
