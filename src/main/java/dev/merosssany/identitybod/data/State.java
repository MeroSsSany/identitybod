package dev.merosssany.identitybod.data;

import dev.merosssany.identitybod.registry.Keybinds;
import net.magister.bookofdragons.entity.util.DragonState;
import net.minecraft.client.KeyMapping;

public enum State {
    SITTING(DragonState.SITTING, Keybinds.SIT),
    SLEEPING(DragonState.SLEEPING, Keybinds.SLEEP),
    IDLE(DragonState.IDLE, null),
    ROAR(null, Keybinds.ROAR);
    
    public final DragonState equivalent;
    public final KeyMapping mapping;
    
    State(DragonState equivalent, KeyMapping key) {
        this.equivalent = equivalent;
        mapping = key;
    }
}