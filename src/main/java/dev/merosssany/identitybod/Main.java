package dev.merosssany.identitybod;

import dev.merosssany.identitybod.manager.ModNetwork;
import dev.merosssany.identitybod.registry.DragonIdentityAbility;
import dev.merosssany.identitybod.registry.commands.DragonEntityArgument;
import dev.merosssany.identitybod.registry.commands.DragonPlayerArgument;
import net.Gabou.identity2.api.IdentityApi;
import net.magister.bookofdragons.entity.ModEntities;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.ArgumentTypeInfos;
import net.minecraft.commands.synchronization.SingletonArgumentInfo;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(Main.modid)
public class Main {
    public static final String modid = "identitybod";
    public static final DeferredRegister<ArgumentTypeInfo<?, ?>> ARGUMENT_TYPES =
            DeferredRegister.create(ForgeRegistries.COMMAND_ARGUMENT_TYPES, "identitybod");
    
    public static final RegistryObject<SingletonArgumentInfo<DragonPlayerArgument>> DRAGON_PLAYER = ARGUMENT_TYPES.register("dragon_player", () ->
                    ArgumentTypeInfos.registerByClass(DragonPlayerArgument.class, SingletonArgumentInfo.contextFree(DragonPlayerArgument::players)));
    
    public static final RegistryObject<SingletonArgumentInfo<DragonEntityArgument>> DRAGON_ENTITY = ARGUMENT_TYPES.register("dragon_entity", () ->
                    ArgumentTypeInfos.registerByClass(DragonEntityArgument.class, SingletonArgumentInfo.contextFree(DragonEntityArgument::dragons))
    );
    
    public Main() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        
        // Register the client setup method
        modEventBus.addListener(this::onClientSetup);
        ARGUMENT_TYPES.register(modEventBus);
        
        ModNetwork.register();
    }
    
    private void onClientSetup(final FMLClientSetupEvent event) {
        // enqueueWork ensures this runs safely on the main thread if needed
        event.enqueueWork(() -> {
            IdentityApi.registerBuiltinAbility(ModEntities.DEADLYNADDER.get(), new DragonIdentityAbility());
            IdentityApi.registerBuiltinAbility(ModEntities.GRONCKLE.get(), new DragonIdentityAbility());
            IdentityApi.registerBuiltinAbility(ModEntities.HIDDEOUS_ZIPPLEBACK.get(), new DragonIdentityAbility());
            IdentityApi.registerBuiltinAbility(ModEntities.MONSTROUSNIGHTMARE.get(), new DragonIdentityAbility());
            IdentityApi.registerBuiltinAbility(ModEntities.NIGHTFURY.get(), new DragonIdentityAbility());
            IdentityApi.registerBuiltinAbility(ModEntities.SKRILL.get(), new DragonIdentityAbility());
            IdentityApi.registerBuiltinAbility(ModEntities.WHISPERING_DEATH.get(), new DragonIdentityAbility());
        });
    }
}