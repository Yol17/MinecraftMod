package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.item.HookItem;
import io.github.yol17.finalera.notebook.FieldNotes;
import io.github.yol17.finalera.notebook.TitanLore;
import java.util.Optional;
import net.minecraft.world.phys.Vec3;
import com.mojang.serialization.Codec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> TYPES = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, FinalEra.MOD_ID);

    /** Lo anotado es del jugador, no del libro: no se pierde al morir ni al extraviarlo. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<FieldNotes>> FIELD_NOTES = TYPES.register("field_notes",
            () -> AttachmentType.builder(() -> FieldNotes.EMPTY).serialize(FieldNotes.CODEC).copyOnDeath()
                    .sync((holder, to) -> holder == to, FieldNotes.STREAM_CODEC).build());

    /** Si la máquina ya le dio su cuaderno. Es una sola vez por jugador, aunque después lo tire. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> NOTEBOOK_GIVEN = TYPES.register("notebook_given",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    /** Lo aprendido de los titanes. También es del jugador. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<TitanLore>> TITAN_LORE = TYPES.register("titan_lore",
            () -> AttachmentType.builder(() -> TitanLore.EMPTY).serialize(TitanLore.CODEC).copyOnDeath()
                    .sync((holder, to) -> holder == to, TitanLore.STREAM_CODEC).build());
    /** Hasta dónde llega la soga del gancho en este momento. La ven todos. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<Vec3>>> ROPE = TYPES.register("rope",
            () -> AttachmentType.<Optional<Vec3>>builder(() -> Optional.empty()).sync(ByteBufCodecs.optional(HookItem.SPOT)).build());

    /** Cuánto lleva ardiendo la antorcha de la mano, en ticks. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> TORCH_SPENT = TYPES.register("torch_spent",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).build());
    /** 0 recién prendida, 1 pareja, 2 por apagarse. La ven todos, para que alumbre igual en cada pantalla. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> TORCH_PHASE = TYPES.register("torch_phase",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).sync(ByteBufCodecs.VAR_INT).build());

    /** Las rocas de un chunk que puso un jugador. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<it.unimi.dsi.fastutil.longs.LongOpenHashSet>> PLAYER_BUILT = TYPES.register("player_built",
            () -> AttachmentType.builder(() -> new it.unimi.dsi.fastutil.longs.LongOpenHashSet()).serialize(io.github.yol17.finalera.gas.PlayerBuilt.CODEC, built -> !built.isEmpty()).build());

    private ModAttachments() {
    }
}
