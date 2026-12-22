package me.peanut.hydrogen.events;

import com.darkmagician6.eventapi.events.Event;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MovementInput;

public final class EventMovementInput implements Event {
    public final EntityPlayerSP player;
    public final MovementInput input;

    public EventMovementInput(EntityPlayerSP player, MovementInput input) {
        this.player = player;
        this.input = input;
    }
}
