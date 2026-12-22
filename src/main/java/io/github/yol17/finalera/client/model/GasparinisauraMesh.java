package io.github.yol17.finalera.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generado por tools/generar_criaturas.py: no editar a mano. */
public final class GasparinisauraMesh {
    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -2.5F, -5.0F, 5.0F, 5.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 15.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(50, 0).addBox(-1.5F, -5.0F, -1.5F, 3.0F, 6.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -0.5F, -4.0F, 0.55F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(18, 15).addBox(-2.0F, -3.0F, -3.0F, 4.0F, 4.0F, 4.0F)
                        .texOffs(22, 24).addBox(-1.5F, -1.5F, -6.0F, 3.0F, 2.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -4.5F, 0.0F, -0.55F, 0.0F, 0.0F));
        PartDefinition tail1 = body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(30, 0).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 3.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, -1.5F, 4.5F, -0.08F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(0, 15).addBox(-1.0F, -0.75F, 0.0F, 2.0F, 2.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 6.5F, 0.05F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 6.5F, 0.05F, 0.0F, 0.0F));
        PartDefinition rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(34, 24).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(-2.2F, 1.0F, -4.0F, 0.35F, 0.0F, 0.0F));
        PartDefinition leftArm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(38, 24).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(2.2F, 1.0F, -4.0F, 0.35F, 0.0F, 0.0F));
        PartDefinition rightThigh = root.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(34, 15).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(-2.0F, 15.0F, 1.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition rightShin = rightThigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(14, 24).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.6F, 0.0F, 0.0F));
        PartDefinition rightFoot = rightShin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(42, 24).addBox(-1.0F, 0.0F, -2.5F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 4.3F, 0.0F, -0.25F, 0.0F, 0.0F));
        PartDefinition leftThigh = root.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(44, 15).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(2.0F, 15.0F, 1.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition leftShin = leftThigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(18, 24).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.6F, 0.0F, 0.0F));
        PartDefinition leftFoot = leftShin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(52, 24).addBox(-1.0F, 0.0F, -2.5F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 4.3F, 0.0F, -0.25F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private GasparinisauraMesh() {
    }
}
