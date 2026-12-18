package de.example.riftkingextras.compat;

import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * UI sounds for every Minecraft version. Some versions hand out SoundEvents fields as SoundEvent, others as
 * Holder&lt;SoundEvent&gt;, and from 26.4 on many block sounds are no fields at all: everything goes through here.
 */
public final class Sounds {
    private Sounds() {}

    /** A sound by its id, e.g. "block.stone.place" (works on every version). */
    public static SoundEvent event(String id) {
        return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id));
    }

    @SuppressWarnings("unchecked")
    private static SoundEvent unwrap(Object ev) {
        if (ev instanceof SoundEvent s) return s;
        if (ev instanceof Holder<?> h) return ((Holder<SoundEvent>) h).value();
        throw new IllegalArgumentException("not a sound: " + ev);
    }

    public static SimpleSoundInstance forUI(Object ev, float pitch) {
        return forUI(ev, pitch, 0.25f);
    }

    public static SimpleSoundInstance forUI(Object ev, float pitch, float volume) {
        SoundEvent s = unwrap(ev);
        //#if MC >= 26.4
        //$ return SimpleSoundInstance.forUI(Holder.direct(s), pitch, volume);
        //#else
        return SimpleSoundInstance.forUI(s, pitch, volume);
        //#endif
    }

    /** Plays a UI sound (any SoundEvent or Holder). */
    public static void play(Object ev, float pitch, float volume) {
        try {
            net.minecraft.client.Minecraft.getInstance().getSoundManager().play(forUI(ev, pitch, volume));
        } catch (RuntimeException ignored) {
        }
    }
}
