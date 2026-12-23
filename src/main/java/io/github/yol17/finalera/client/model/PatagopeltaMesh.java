package io.github.yol17.finalera.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generado por tools/generar_criaturas.py: no editar a mano. */
public final class PatagopeltaMesh {
    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -3.5F, -8.0F, 12.0F, 7.0F, 16.0F),
                PartPose.offsetAndRotation(0.0F, 16.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition shield = body.addOrReplaceChild("shield", CubeListBuilder.create()
                        .texOffs(56, 0).addBox(-6.5F, -1.5F, -7.5F, 13.0F, 2.0F, 15.0F)
                        .texOffs(0, 23).addBox(-4.5F, -2.5F, -6.0F, 9.0F, 1.0F, 12.0F),
                PartPose.offsetAndRotation(0.0F, -3.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition spikes = body.addOrReplaceChild("spikes", CubeListBuilder.create()
                        .texOffs(52, 36).addBox(-10.0F, -1.0F, -7.5F, 4.0F, 2.0F, 2.0F)
                        .texOffs(64, 36).addBox(-10.0F, -1.0F, -4.0F, 4.0F, 2.0F, 2.0F)
                        .texOffs(76, 36).addBox(-10.0F, -1.0F, 1.0F, 4.0F, 2.0F, 2.0F)
                        .texOffs(88, 36).addBox(-10.0F, -1.0F, 5.0F, 4.0F, 2.0F, 2.0F)
                        .texOffs(100, 36).addBox(6.0F, -1.0F, -7.5F, 4.0F, 2.0F, 2.0F)
                        .texOffs(112, 36).addBox(6.0F, -1.0F, -4.0F, 4.0F, 2.0F, 2.0F)
                        .texOffs(0, 46).addBox(6.0F, -1.0F, 1.0F, 4.0F, 2.0F, 2.0F)
                        .texOffs(12, 46).addBox(6.0F, -1.0F, 5.0F, 4.0F, 2.0F, 2.0F)
                        .texOffs(24, 46).addBox(-3.0F, -5.0F, -5.0F, 1.0F, 2.0F, 2.0F)
                        .texOffs(30, 46).addBox(-3.0F, -5.0F, -1.0F, 1.0F, 2.0F, 2.0F)
                        .texOffs(36, 46).addBox(-3.0F, -5.0F, 3.0F, 1.0F, 2.0F, 2.0F)
                        .texOffs(42, 46).addBox(2.0F, -5.0F, -5.0F, 1.0F, 2.0F, 2.0F)
                        .texOffs(48, 46).addBox(2.0F, -5.0F, -1.0F, 1.0F, 2.0F, 2.0F)
                        .texOffs(54, 46).addBox(2.0F, -5.0F, 3.0F, 1.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(94, 23).addBox(-2.5F, -2.5F, -5.0F, 5.0F, 5.0F, 6.0F)
                        .texOffs(60, 46).addBox(-1.5F, 0.0F, -6.5F, 3.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, -7.5F, 0.15F, 0.0F, 0.0F));
        PartDefinition tail1 = body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(42, 23).addBox(-3.0F, -2.0F, 0.0F, 6.0F, 5.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, -0.5F, 7.5F, -0.12F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(70, 23).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 9.0F)
                        .texOffs(70, 46).addBox(-3.0F, -0.5F, 1.0F, 6.0F, 1.0F, 2.0F)
                        .texOffs(86, 46).addBox(-2.5F, -0.5F, 5.0F, 5.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, 7.5F, -0.05F, 0.0F, 0.0F));
        PartDefinition rightFrontLeg = root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(28, 36).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.5F, 3.0F),
                PartPose.offsetAndRotation(-4.3F, 18.5F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftFrontLeg = root.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .texOffs(40, 36).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 5.5F, 3.0F),
                PartPose.offsetAndRotation(4.3F, 18.5F, -5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition rightHindLeg = root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(0, 36).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 6.0F, 4.0F),
                PartPose.offsetAndRotation(-4.3F, 18.0F, 5.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftHindLeg = root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .texOffs(14, 36).addBox(-1.5F, 0.0F, -2.0F, 3.0F, 6.0F, 4.0F),
                PartPose.offsetAndRotation(4.3F, 18.0F, 5.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private PatagopeltaMesh() {
    }
}
