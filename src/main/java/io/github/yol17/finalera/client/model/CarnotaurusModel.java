package io.github.yol17.finalera.client.model;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Carnotaurus;
import io.github.yol17.finalera.entity.Dinosaur.Action;
import java.util.List;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class CarnotaurusModel extends HierarchicalModel<Carnotaurus> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "carnotaurus"), "main");
    private static final float DEG = Mth.DEG_TO_RAD;

    private final ModelPart root;
    private final List<ModelPart> parts;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart[] arms;
    private final ModelPart[] tail;
    private final ModelPart[] thighs = new ModelPart[2];
    private final ModelPart[] shins = new ModelPart[2];
    private final ModelPart[] ankles = new ModelPart[2];
    private final ModelPart[] feet = new ModelPart[2];

    public CarnotaurusModel(ModelPart root) {
        this.root = root;
        parts = root.getAllParts().toList();
        body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        arms = new ModelPart[] {body.getChild("right_arm"), body.getChild("left_arm")};
        ModelPart tail1 = body.getChild("tail1");
        ModelPart tail2 = tail1.getChild("tail2");
        ModelPart tail3 = tail2.getChild("tail3");
        tail = new ModelPart[] {tail1, tail2, tail3, tail3.getChild("tail4")};
        String[] sides = {"right", "left"};
        for (int i = 0; i < 2; i++) {
            thighs[i] = root.getChild(sides[i] + "_thigh");
            shins[i] = thighs[i].getChild(sides[i] + "_shin");
            ankles[i] = shins[i].getChild(sides[i] + "_ankle");
            feet[i] = ankles[i].getChild(sides[i] + "_foot");
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Carnotaurus entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        // Los animales grandes dan pasos más largos y lentos.
        pose(entity, limbSwing * 0.69F, limbSwingAmount, age, headYaw, headPitch);
        PoseBlend.apply(entity, parts, age);
    }

    private void pose(Carnotaurus entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float headScale = 1.0F + 0.35F * (1.0F - entity.getGrowth());
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        Action action = entity.getAction();
        float breath = Mth.sin(age * 0.07F);
        if (action == Action.SLEEP || entity.isInSittingPose()) {
            body.y += 13.0F;
            for (int i = 0; i < 2; i++) {
                thighs[i].y += 13.0F;
                thighs[i].xRot = -1.15F;
                shins[i].xRot = 2.35F;
                ankles[i].xRot = -2.2F;
                feet[i].xRot = 1.0F;
            }
        } else {
            float swing = Mth.clamp(limbSwingAmount * 1.2F, 0.0F, 1.0F);
            for (int i = 0; i < 2; i++) {
                float phase = limbSwing * 0.6F + i * Mth.PI;
                float lift = Math.max(0.0F, Mth.sin(phase));
                thighs[i].xRot += Mth.cos(phase) * 0.65F * swing;
                shins[i].xRot += lift * 0.6F * swing;
                ankles[i].xRot -= lift * 0.35F * swing;
                feet[i].xRot += (lift * 0.7F - Mth.cos(phase) * 0.45F) * swing;
            }
            body.y += Mth.cos(limbSwing * 1.2F) * 1.0F * swing;
            body.zRot = Mth.cos(limbSwing * 0.6F) * 0.04F * swing;
            neck.xRot += Mth.cos(limbSwing * 1.2F) * 0.06F * swing;
        }
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot = Mth.sin(age * 0.06F - i * 0.6F) * 0.08F + Mth.cos(limbSwing * 0.6F - i * 0.5F) * 0.14F * limbSwingAmount;
        }
        arms[0].xRot += Mth.sin(age * 0.11F) * 0.15F;
        arms[1].xRot -= Mth.sin(age * 0.11F) * 0.15F;
        switch (action) {
            case SLEEP -> {
                neck.xRot = 0.3F + breath * 0.03F;
                head.xRot = -0.15F;
                tail[0].yRot = 0.3F;
                tail[1].yRot = 0.4F;
                tail[2].yRot = 0.4F;
            }
            case WARN -> {
                neck.xRot = -0.95F;
                head.xRot = 0.6F + Mth.sin(age * 1.4F) * 0.05F;
                jaw.xRot = 0.6F + Mth.sin(age * 1.4F) * 0.06F;
            }
            case CHARGE -> {
                // Cabeza gacha, cuernos al frente.
                body.xRot = 0.12F;
                neck.xRot = 0.05F;
                head.xRot = 0.35F;
            }
            case STUN -> {
                neck.xRot = 0.15F + Mth.sin(age * 0.2F) * 0.08F;
                neck.zRot = Mth.sin(age * 0.25F) * 0.2F;
                head.zRot = Mth.sin(age * 0.25F + 0.6F) * 0.2F;
                jaw.xRot = 0.3F;
                body.zRot = Mth.sin(age * 0.2F) * 0.05F;
            }
            default -> {
                neck.xRot += breath * 0.02F;
                neck.yRot = headYaw * DEG * 0.4F;
                head.yRot = headYaw * DEG * 0.5F;
                head.xRot += headPitch * DEG * 0.7F;
                if (attackTime > 0.0F) {
                    float bite = Mth.sin(attackTime * Mth.PI);
                    neck.xRot += bite * 0.5F;
                    jaw.xRot = bite * 0.7F;
                }
            }
        }
    }
}
