package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.entity.Trait;
import com.mojang.serialization.Codec;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.FossilBone;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, FinalEra.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BoneCondition>> CONDITION =
            COMPONENTS.registerComponentType("condition", builder -> builder.persistent(BoneCondition.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodec(BoneCondition.CODEC)));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FossilBone>> BONE =
            COMPONENTS.registerComponentType("bone", builder -> builder.persistent(FossilBone.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodec(FossilBone.CODEC)));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Species>> SPECIES =
            COMPONENTS.registerComponentType("species", builder -> builder.persistent(Species.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodec(Species.CODEC)));

    /** Porcentaje de ADN vivo. Sin este dato, la muestra es solo de fósil. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GENOME =
            COMPONENTS.registerComponentType("genome", builder -> builder.persistent(ExtraCodecs.intRange(0, 100))
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Huevo puesto por un animal salvaje: lo que nace no es un clon y no se domestica. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> WILD =
            COMPONENTS.registerComponentType("wild", builder -> builder.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    /** Cuánta fuerza guarda una celda, de 0 a 100. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGE =
            COMPONENTS.registerComponentType("charge", builder -> builder.persistent(ExtraCodecs.intRange(0, 100))
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Lo que le agregó la mesa de genes a un huevo. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Trait>> TRAIT =
            COMPONENTS.registerComponentType("trait", builder -> builder.persistent(Trait.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodec(Trait.CODEC)));

    /** De qué animal salvaje es una muestra de ADN. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.resources.ResourceLocation>> ANIMAL =
            COMPONENTS.registerComponentType("animal", builder -> builder.persistent(net.minecraft.resources.ResourceLocation.CODEC)
                    .networkSynchronized(net.minecraft.resources.ResourceLocation.STREAM_CODEC));

    /** Cuánto estaba gastado algo de hierro antes de oxidarse en la caída. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RUST =
            COMPONENTS.registerComponentType("rust", builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Qué era un pedazo de hierro oxidado. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.resources.ResourceLocation>> METAL =
            COMPONENTS.registerComponentType("metal", builder -> builder.persistent(net.minecraft.resources.ResourceLocation.CODEC)
                    .networkSynchronized(net.minecraft.resources.ResourceLocation.STREAM_CODEC));

    /** Templado en la forja: dura la mitad más. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> TEMPERED =
            COMPONENTS.registerComponentType("tempered", builder -> builder.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    private ModDataComponents() {
    }
}
