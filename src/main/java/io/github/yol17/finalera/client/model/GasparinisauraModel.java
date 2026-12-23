package io.github.yol17.finalera.client.model;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.entity.Gasparinisaura;
import java.util.List;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class GasparinisauraModel extends HierarchicalModel<Gasparinisaura> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "gasparinisaura"), "main");
    private static final float DEG = Mth.DEG_TO_RAD;

    private final ModelPart root;
    private final List<ModelPart> parts;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart[] tail;
    private final ModelPart[] arms;
    private final ModelPart[] thighs;
    private final ModelPart[] shins;
    private final ModelPart[] feet;

    public GasparinisauraModel(ModelPart root) {
        this.root = root;
        parts = root.getAllParts().toList();
        body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        ModelPart tail1 = body.getChild("tail1");
        ModelPart tail2 = tail1.getChild("tail2");
        tail = new ModelPart[] {tail1, tail2, tail2.getChild("tail3")};
        arms = new ModelPart[] {body.getChild("right_arm"), body.getChild("left_arm")};
        thighs = new ModelPart[] {root.getChild("right_thigh"), root.getChild("left_thigh")};
        shins = new ModelPart[] {thighs[0].getChild("right_shin"), thighs[1].getChild("left_shin")};
        feet = new ModelPart[] {shins[0].getChild("right_foot"), shins[1].getChild("left_foot")};
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Gasparinisaura entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        // Los animales grandes dan pasos más largos y lentos.
        pose(entity, limbSwing * 1.3F, limbSwingAmount, age, headYaw, headPitch);
        PoseBlend.apply(entity, parts, age);
    }

    private void pose(Gasparinisaura entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // Las crías tienen la cabeza grande.
        float headScale = 1.0F + 0.4F * (1.0F - entity.getGrowth());
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;

        boolean sleeping = entity.isSleeping();
        if (sleeping || entity.isInSittingPose()) {
            body.y += 5.5F;
            for (int i = 0; i < 2; i++) {
                thighs[i].y += 5.5F;
                thighs[i].xRot = -1.35F;
                shins[i].xRot = 2.6F;
                feet[i].xRot = -1.25F;
            }
            if (sleeping) {
                neck.xRot = 1.35F + 0.04F * Mth.sin(age * 0.06F);
                head.xRot = -1.2F;
                tail[0].yRot = 0.5F;
                tail[1].yRot = 0.7F;
                tail[2].yRot = 0.7F;
                return;
            }
        } else {
            float swing = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
            for (int i = 0; i < 2; i++) {
                float phase = limbSwing * 0.9F + i * Mth.PI;
                thighs[i].xRot += Mth.cos(phase) * 0.9F * swing;
                shins[i].xRot += Math.max(0.0F, Mth.sin(phase)) * 0.9F * swing;
                feet[i].xRot -= Mth.cos(phase) * 0.5F * swing;
            }
            body.y += Mth.cos(limbSwing * 1.8F) * 0.6F * swing;
            neck.xRot += Mth.cos(limbSwing * 1.8F) * 0.12F * swing;
        }

        if (entity.getAction() == Dinosaur.Action.GRAZE) {
            neck.xRot = 1.5F;
            head.xRot = 0.1F + 0.15F * Mth.sin(age * 0.6F);
        } else {
            neck.yRot = headYaw * DEG * 0.4F;
            head.yRot = headYaw * DEG * 0.6F;
            head.xRot += headPitch * DEG;
        }
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot = Mth.sin(age * 0.07F - i * 0.7F) * 0.12F + Mth.cos(limbSwing * 0.9F - i * 0.6F) * 0.2F * limbSwingAmount;
        }
        arms[0].xRot += Mth.sin(age * 0.09F) * 0.08F;
        arms[1].xRot -= Mth.sin(age * 0.09F) * 0.08F;
    }
}
