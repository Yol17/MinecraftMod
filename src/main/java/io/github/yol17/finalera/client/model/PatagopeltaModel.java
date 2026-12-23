package io.github.yol17.finalera.client.model;

import io.github.yol17.finalera.entity.Dinosaur.Action;
import io.github.yol17.finalera.entity.Patagopelta;
import java.util.List;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

public class PatagopeltaModel extends HierarchicalModel<Patagopelta> {
    private static final String[] LEGS = {"right_front_leg", "left_front_leg", "right_hind_leg", "left_hind_leg"};
    private final ModelPart root;
    private final List<ModelPart> parts;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart[] tail;
    private final ModelPart[] legs = new ModelPart[4];

    public PatagopeltaModel(ModelPart root) {
        this.root = root;
        parts = root.getAllParts().toList();
        body = root.getChild("body");
        head = body.getChild("head");
        ModelPart tail1 = body.getChild("tail1");
        tail = new ModelPart[] {tail1, tail1.getChild("tail2")};
        for (int i = 0; i < 4; i++) {
            legs[i] = root.getChild(LEGS[i]);
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Patagopelta entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        Action action = entity.getAction();
        boolean low = action == Action.SLEEP || action == Action.WARN || entity.isInSittingPose();
        if (low) {
            // Pegado al suelo, solo queda a la vista la coraza.
            body.y += 4.5F;
            for (int i = 0; i < 4; i++) {
                legs[i].y += 4.0F;
                legs[i].xRot = i < 2 ? -1.45F : 1.45F;
            }
        } else {
            for (int i = 0; i < 4; i++) {
                legs[i].xRot = Mth.cos(limbSwing * 0.9F + (i == 0 || i == 3 ? 0.0F : Mth.PI)) * 0.9F * limbSwingAmount;
            }
            body.zRot = Mth.cos(limbSwing * 0.9F) * 0.05F * limbSwingAmount;
        }
        if (action == Action.WARN) {
            head.xRot = 0.35F;
            head.z += 2.0F;
            body.xRot = Mth.sin(age * 0.9F) * 0.015F;
        } else if (action == Action.GRAZE) {
            head.xRot = 0.7F + Mth.sin(age * 0.5F) * 0.12F;
        } else if (action != Action.SLEEP) {
            head.yRot = headYaw * Mth.DEG_TO_RAD * 0.7F;
            head.xRot += headPitch * Mth.DEG_TO_RAD * 0.7F;
        }
        for (int i = 0; i < 2; i++) {
            tail[i].yRot = Mth.sin(age * 0.06F - i * 0.7F) * 0.1F + Mth.cos(limbSwing * 0.9F - i * 0.6F) * 0.2F * limbSwingAmount;
        }
        PoseBlend.apply(entity, parts, age);
    }
}
