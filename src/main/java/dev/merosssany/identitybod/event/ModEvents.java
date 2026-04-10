package dev.merosssany.identitybod.event;

import dev.merosssany.identitybod.registry.Keybinds;
import dev.merosssany.identitybod.registry.commands.ModCommands;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public class ModEvents {
    
    // --- FORGE BUS (Server/General events) ---
    @Mod.EventBusSubscriber(modid = "identitybod", bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class ForgeEvents {
        @SubscribeEvent
        public static void onRegisterCommands(RegisterCommandsEvent event) {
            ModCommands.register(event.getDispatcher());
        }
    }
    
    // --- MOD BUS (Startup/Client Setup events) ---
    @Mod.EventBusSubscriber(modid = "identitybod", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            Keybinds.register(event);
        }
    }
}