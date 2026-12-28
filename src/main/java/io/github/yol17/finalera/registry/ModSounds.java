package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Los archivos salen de tools/sonidos. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, FinalEra.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> CARNOTAURUS_ROAR = sound("carnotaurus.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> CARNOTAURUS_AMBIENT = sound("carnotaurus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CARNOTAURUS_HURT = sound("carnotaurus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CARNOTAURUS_DEATH = sound("carnotaurus.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CARNOTAURUS_STUNNED = sound("carnotaurus.stunned");
    public static final DeferredHolder<SoundEvent, SoundEvent> CARNOTAURUS_SNORT = sound("carnotaurus.snort");
    public static final DeferredHolder<SoundEvent, SoundEvent> CARNOTAURUS_SNAP = sound("carnotaurus.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> CARNOTAURUS_BABY = sound("carnotaurus.baby");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVERN_DRIP = sound("cavern.drip");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVERN_ECHO = sound("cavern.echo");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVERN_RUMBLE = sound("cavern.rumble");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, name)));
    }

    private ModSounds() {
    }
}
