package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.HashMap;
import java.util.Map;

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
    /** La caída del comienzo: el viaje, el tramo que se estira si el otro lado tarda, y el final. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FALL_DESCENT = sound("fall.descent");
    public static final DeferredHolder<SoundEvent, SoundEvent> FALL_HOLD = sound("fall.hold");
    public static final DeferredHolder<SoundEvent, SoundEvent> FALL_ENDING = sound("fall.ending");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVERN_DRIP = sound("cavern.drip");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVERN_ECHO = sound("cavern.echo");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAVERN_RUMBLE = sound("cavern.rumble");

    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> TITANS = new HashMap<>();

    static {
        titans(sound("titan_arthropleura.burst"), sound("titan_arthropleura.charge"), sound("titan_arthropleura.charge_warn"), sound("titan_arthropleura.clang"),
                sound("titan_arthropleura.crash"), sound("titan_arthropleura.crust"), sound("titan_arthropleura.curl_warn"), sound("titan_arthropleura.death"),
                sound("titan_arthropleura.dig"), sound("titan_arthropleura.erupt_warn"), sound("titan_arthropleura.hurt"), sound("titan_arthropleura.roar"),
                sound("titan_arthropleura.roll"), sound("titan_arthropleura.siege_warn"), sound("titan_arthropleura.step"), sound("titan_arthropleura.stunned"),
                sound("titan_arthropleura.thrash"), sound("titan_arthropleura.thrash_warn"), sound("titan_arthropleura.trapped"), sound("titan_arthropleura.tunnel"),
                sound("titan_arthropleura.wildfire"), sound("titan_arthropleura.wildfire_warn"));
        titans(sound("titan_meganeura.bolt"), sound("titan_meganeura.buck_warn"), sound("titan_meganeura.charged"), sound("titan_meganeura.chase"),
                sound("titan_meganeura.crash"), sound("titan_meganeura.death"), sound("titan_meganeura.discharge"), sound("titan_meganeura.discharge_warn"),
                sound("titan_meganeura.dive"), sound("titan_meganeura.dive_warn"), sound("titan_meganeura.flap"), sound("titan_meganeura.gust"),
                sound("titan_meganeura.gust_warn"), sound("titan_meganeura.hurt"), sound("titan_meganeura.perch"), sound("titan_meganeura.roar"),
                sound("titan_meganeura.scream"), sound("titan_meganeura.snatch"), sound("titan_meganeura.spark"), sound("titan_meganeura.stunned"),
                sound("titan_meganeura.swerve"), sound("titan_meganeura.swerve_warn"), sound("titan_meganeura.tempest_warn"), sound("titan_meganeura.tip"));
        titans(sound("titan_pholiderpeton.beached"), sound("titan_pholiderpeton.bite"), sound("titan_pholiderpeton.bite_warn"), sound("titan_pholiderpeton.breathe"),
                sound("titan_pholiderpeton.bubbles"), sound("titan_pholiderpeton.death"), sound("titan_pholiderpeton.drag"), sound("titan_pholiderpeton.eat"),
                sound("titan_pholiderpeton.gas_burst"), sound("titan_pholiderpeton.hurt"), sound("titan_pholiderpeton.land"), sound("titan_pholiderpeton.leap"),
                sound("titan_pholiderpeton.leap_warn"), sound("titan_pholiderpeton.release"), sound("titan_pholiderpeton.roar"), sound("titan_pholiderpeton.spit"),
                sound("titan_pholiderpeton.spit_warn"), sound("titan_pholiderpeton.splat"), sound("titan_pholiderpeton.stranded"), sound("titan_pholiderpeton.swat"),
                sound("titan_pholiderpeton.tail"), sound("titan_pholiderpeton.tail_warn"), sound("titan_pholiderpeton.wave"), sound("titan_pholiderpeton.wave_run"),
                sound("titan_pholiderpeton.wave_warn"), sound("titan_pholiderpeton.whirl"));
        titans(sound("music.arthropleura_1"), sound("music.arthropleura_2"), sound("music.arthropleura_3"),
                sound("music.pholiderpeton_1"), sound("music.pholiderpeton_2"), sound("music.pholiderpeton_3"),
                sound("music.meganeura_1"), sound("music.meganeura_2"), sound("music.meganeura_3"),
                sound("music.meganeura_gather"), sound("music.meganeura_tempest"));
    }

    /** El sonido de un titán por su nombre, como "titan_meganeura.dive_warn". tools/verificar.py controla que existan. */
    public static SoundEvent titan(String name) {
        return TITANS.get(name).get();
    }

    @SafeVarargs
    private static void titans(DeferredHolder<SoundEvent, SoundEvent>... all) {
        for (DeferredHolder<SoundEvent, SoundEvent> one : all) {
            TITANS.put(one.getId().getPath(), one);
        }
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, name)));
    }

    private ModSounds() {
    }
}
