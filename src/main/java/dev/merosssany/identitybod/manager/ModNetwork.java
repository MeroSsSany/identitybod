package dev.merosssany.identitybod.manager;

import dev.merosssany.identitybod.Main;
import dev.merosssany.identitybod.data.packet.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {
    private static SimpleChannel INSTANCE;
    private static int id;
    private static int id() { return id++; }
    
    public static void register() {
        INSTANCE = NetworkRegistry.ChannelBuilder
                .named(new ResourceLocation(Main.modid, "identitybod"))
                .networkProtocolVersion(() -> "1.0")
                .clientAcceptedVersions(s -> true)
                .serverAcceptedVersions(s -> true)
                .simpleChannel();
        
        INSTANCE.messageBuilder(MovementPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(MovementPacket::encode)
                .decoder(MovementPacket::new)
                .consumerMainThread(MovementPacket::handle)
                .add();
        
        INSTANCE.messageBuilder(StatePacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(StatePacket::encode)
                .decoder(StatePacket::new)
                .consumerMainThread(StatePacket::handle)
                .add();
        
        INSTANCE.messageBuilder(StateBroadcastPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StateBroadcastPacket::encode)
                .decoder(StateBroadcastPacket::new)
                .consumerMainThread(StateBroadcastPacket::handle)
                .add();
        
        INSTANCE.messageBuilder(AbilityHeldPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(AbilityHeldPacket::encode)
                .decoder(AbilityHeldPacket::new)
                .consumerMainThread(AbilityHeldPacket::handle)
                .add();
        
        INSTANCE.messageBuilder(ClientAbilityHeldPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClientAbilityHeldPacket::encode)
                .decoder(ClientAbilityHeldPacket::new)
                .consumerMainThread(ClientAbilityHeldPacket::handle)
                .add();
        
        INSTANCE.messageBuilder(AgeUpdatePacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AgeUpdatePacket::encode)
                .decoder(AgeUpdatePacket::new)
                .consumerMainThread(AgeUpdatePacket::handle)
                .add();
        
        INSTANCE.messageBuilder(NBTSyncPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(NBTSyncPacket::encode)
                .decoder(NBTSyncPacket::new)
                .consumerMainThread(NBTSyncPacket::handle)
                .add();
    }
    
    public static <MSG> void sendToNearbyPlayers(MSG packet, ServerPlayer sender) {
        INSTANCE.send(
                PacketDistributor.TRACKING_ENTITY.with(() -> sender),
                packet
        );
    }
    
    public static <MSG> void sendToServer(MSG packet) {
        INSTANCE.sendToServer(packet);
    }
    
    public static <MSG> void sendToAllPlayers(MSG packet) {
        INSTANCE.send(PacketDistributor.ALL.noArg(), packet);
    }
}
