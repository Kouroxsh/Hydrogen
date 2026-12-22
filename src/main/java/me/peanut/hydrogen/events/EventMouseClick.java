package me.peanut.hydrogen.events;

import com.darkmagician6.eventapi.events.Event;
import net.minecraft.entity.Entity;

/**
 * Created by peanut on 26/07/2021
 */
public class EventMouseClick implements Event {
    public final Entity target;

    public EventMouseClick(Entity target) {
        this.target = target;
    }
}
