package io.github.yol17.finalera.client.model;

import io.github.yol17.finalera.entity.Dinosaur;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;

/** Pasa de una pose a otra en medio segundo, en vez de cambiar de golpe. */
final class PoseBlend {
    private static final float TICKS = 10.0F;
    private static final int VALUES = 4;

    static void apply(Dinosaur entity, List<ModelPart> parts, float age) {
        Dinosaur.PoseMemory memory = entity.poseMemory;
        int key = entity.getAction().ordinal() * 2 + (entity.isInSittingPose() ? 1 : 0);
        if (memory.last == null || memory.last.length != parts.size() * VALUES) {
            memory.last = new float[parts.size() * VALUES];
            memory.key = key;
            memory.from = null;
        } else if (key != memory.key) {
            memory.key = key;
            memory.from = memory.last.clone();
            memory.since = age;
        }
        float t = (age - memory.since) / TICKS;
        if (memory.from != null && (t >= 1.0F || t < 0.0F)) {
            memory.from = null;
        }
        float ease = t * t * (3.0F - 2.0F * t);
        for (int i = 0; i < parts.size(); i++) {
            ModelPart part = parts.get(i);
            int at = i * VALUES;
            if (memory.from != null) {
                part.xRot = mix(memory.from[at], part.xRot, ease);
                part.yRot = mix(memory.from[at + 1], part.yRot, ease);
                part.zRot = mix(memory.from[at + 2], part.zRot, ease);
                part.y = mix(memory.from[at + 3], part.y, ease);
            }
            memory.last[at] = part.xRot;
            memory.last[at + 1] = part.yRot;
            memory.last[at + 2] = part.zRot;
            memory.last[at + 3] = part.y;
        }
    }

    private static float mix(float from, float to, float t) {
        return from + (to - from) * t;
    }

    private PoseBlend() {
    }
}
