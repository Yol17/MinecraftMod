package io.github.yol17.finalera.client.model;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.entity.Dinosaur.Action;
import java.util.List;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class AmargasaurusModel<T extends Dinosaur> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "amargasaurus"), "main");
    private static final float DEG = Mth.DEG_TO_RAD;

    private final ModelPart root;
    private final List<ModelPart> parts;
    private final ModelPart body;
    private final ModelPart[] neck;
    private final ModelPart head;
    private final ModelPart[] tail;
    /** Delantera derecha, delantera izquierda, trasera derecha, trasera izquierda. */
    private final ModelPart[] legs;
    private final ModelPart[] shins;
    /** Cuánto baja el cuerpo al echarse. */
    private final float drop;

    public AmargasaurusModel(ModelPart root) {
        this(root, 7.5F);
    }

    public AmargasaurusModel(ModelPart root, float drop) {
        this.drop = drop;
        this.root = root;
        parts = root.getAllParts().toList();
        body = root.getChild("body");
        ModelPart neck1 = body.getChild("neck1");
        ModelPart neck2 = neck1.getChild("neck2");
        neck = new ModelPart[] {neck1, neck2, neck2.getChild("neck3")};
        head = neck[2].getChild("head");
        ModelPart tail1 = body.getChild("tail1");
        ModelPart tail2 = tail1.getChild("tail2");
        ModelPart tail3 = tail2.getChild("tail3");
        tail = new ModelPart[] {tail1, tail2, tail3, tail3.getChild("tail4")};
        String[] names = {"right_front", "left_front", "right_hind", "left_hind"};
        legs = new ModelPart[4];
        shins = new ModelPart[4];
        for (int i = 0; i < 4; i++) {
            legs[i] = root.getChild(names[i] + "_leg");
            shins[i] = legs[i].getChild(names[i] + "_shin");
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        // Los animales grandes dan pasos más largos y lentos.
        pose(entity, limbSwing * 0.75F, limbSwingAmount, age, headYaw, headPitch);
        PoseBlend.apply(entity, parts, age);
    }

    private void pose(T entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float headScale = 1.0F + 0.5F * (1.0F - entity.getGrowth());
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        Action action = entity.getAction();
        boolean lying = action == Action.SLEEP || entity.isInSittingPose();
        if (lying) {
            body.y += drop;
            for (int i = 0; i < 4; i++) {
                legs[i].y += drop;
                legs[i].xRot = i < 2 ? -1.2F : -1.0F;
                shins[i].xRot = i < 2 ? 2.3F : 2.1F;
            }
        } else {
            float swing = Mth.clamp(limbSwingAmount * 1.4F, 0.0F, 1.0F);
            for (int i = 0; i < 4; i++) {
                // Paso pesado: cada pata va un cuarto de ciclo detrás de la anterior.
                float phase = limbSwing * 0.55F + new float[] {0.0F, Mth.PI, 1.5F * Mth.PI, 0.5F * Mth.PI}[i];
                legs[i].xRot += Mth.cos(phase) * 0.55F * swing;
                shins[i].xRot += Math.max(0.0F, Mth.sin(phase)) * 0.6F * swing;
            }
            body.zRot = Mth.cos(limbSwing * 0.55F) * 0.03F * swing;
        }
        float breath = Mth.sin(age * 0.05F);
        if (action == Action.SLEEP) {
            neck[0].xRot = 0.35F + breath * 0.02F;
            neck[1].xRot = 0.1F;
            neck[1].yRot = 0.5F;
            neck[2].yRot = 0.6F;
            neck[2].xRot = 0.0F;
            head.xRot = -0.3F;
            for (ModelPart part : tail) {
                part.yRot = 0.35F;
            }
            return;
        }
        if (action == Action.GRAZE) {
            neck[0].xRot = 0.55F;
            neck[1].xRot = 0.45F + Mth.sin(age * 0.15F) * 0.05F;
            neck[2].xRot = 0.1F;
            head.xRot = 0.1F + Mth.sin(age * 0.5F) * 0.12F;
        } else if (action == Action.WARN) {
            // Baja el cuello y muestra las púas.
            neck[0].xRot = -0.05F;
            neck[1].xRot = 0.35F + Mth.sin(age * 0.6F) * 0.06F;
            neck[2].xRot = 0.35F;
            head.xRot = -0.4F;
        } else {
            neck[0].xRot += breath * 0.03F;
            neck[1].xRot += breath * 0.02F;
            head.xRot += headPitch * DEG * 0.5F;
        }
        for (ModelPart part : neck) {
            part.yRot = headYaw * DEG * 0.2F;
        }
        head.yRot = headYaw * DEG * 0.3F;
        // El coletazo barre de lado a lado.
        float whip = attackTime > 0.0F ? Mth.sin(attackTime * Mth.TWO_PI) * 0.7F : action == Action.WARN ? Mth.sin(age * 0.5F) * 0.3F : 0.0F;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot = Mth.sin(age * 0.05F - i * 0.6F) * 0.08F + Mth.cos(limbSwing * 0.55F - i * 0.5F) * 0.1F * limbSwingAmount + whip;
        }
    }

    /** Dos cofres a los costados, como alforjas. */
    public static LayerDefinition createChests() {
        net.minecraft.client.model.geom.builders.MeshDefinition mesh = new net.minecraft.client.model.geom.builders.MeshDefinition();
        mesh.getRoot().addOrReplaceChild("chests", CubeListBuilder.create()
                .texOffs(0, 0).addBox(8.0F, -5.0F, -1.0F, 4.0F, 9.0F, 11.0F)
                .texOffs(0, 0).mirror().addBox(-12.0F, -5.0F, -1.0F, 4.0F, 9.0F, 11.0F).mirror(false)
                .texOffs(0, 20).addBox(-8.5F, -10.0F, 3.0F, 17.0F, 1.0F, 3.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }
}
