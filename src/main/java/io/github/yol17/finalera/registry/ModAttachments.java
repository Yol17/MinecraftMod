package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.notebook.FieldNotes;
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

    private ModAttachments() {
    }
}
