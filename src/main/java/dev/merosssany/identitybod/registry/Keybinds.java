package dev.merosssany.identitybod.registry;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;

public class Keybinds {
    public static final KeyMapping FREE_LOOK = new KeyMapping(
            "key.identitybod.freelook", // The translation key
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT_CONTROL, // Default key
            "category.identitybod.name" // Category in the menu
    );
    
    public static final KeyMapping SIT = new KeyMapping(
            "key.identitybod.sit", // The translation key
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT_SHIFT, // Default key
            "category.identitybod.name" // Category in the menu
    );
    
    public static final KeyMapping SLEEP = new KeyMapping(
            "key.identitybod.sleep", // The translation key
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_RIGHT_SHIFT, // Default key
            "category.identitybod.name" // Category in the menu
    );
    
    public static final KeyMapping ROAR = new KeyMapping(
            "key.identitybod.roar", // The translation key
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_MOUSE_BUTTON_RIGHT, // Default key
            "category.identitybod.name" // Category in the menu
    );
    
    public static final KeyMapping FLY = new KeyMapping(
            "key.identitybod.fly",
            KeyConflictContext.IN_GAME,
            KeyModifier.SHIFT,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_SPACE,
            "category.identitybod.name"
    );
    
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(FREE_LOOK);
        event.register(SIT);
        event.register(SLEEP);
        event.register(ROAR);
        event.register(FLY);
    }
}
