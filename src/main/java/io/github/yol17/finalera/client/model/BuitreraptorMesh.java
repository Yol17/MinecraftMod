package io.github.yol17.finalera.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generado por tools/generar_criaturas.py: no editar a mano. */
public final class BuitreraptorMesh {
    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.0F, -2.5F, -4.0F, 4.0F, 5.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 15.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(56, 0).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 7.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, -3.5F, 0.5F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(46, 22).addBox(-1.5F, -2.5F, -2.5F, 3.0F, 3.0F, 4.0F)
                        .texOffs(36, 13).addBox(-1.0F, -1.5F, -8.0F, 2.0F, 2.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -5.5F, 0.0F, -0.5F, 0.0F, 0.0F));
        PartDefinition crest = head.addOrReplaceChild("crest", CubeListBuilder.create()
                        .texOffs(20, 30).addBox(-0.5F, -2.0F, 0.0F, 1.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 1.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition tail1 = body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(0, 13).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, -1.5F, 3.5F, -0.05F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(18, 13).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 8.0F)
                        .texOffs(0, 30).addBox(-2.0F, 0.0F, 2.0F, 4.0F, 1.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 6.5F, 0.03F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 1.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 7.5F, 0.03F, 0.0F, 0.0F));
        PartDefinition rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(38, 30).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                        .texOffs(24, 0).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 5.0F, 7.0F),
                PartPose.offsetAndRotation(-2.0F, -0.5F, -3.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition leftArm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(42, 30).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F)
                        .texOffs(40, 0).addBox(0.0F, 0.0F, 0.0F, 1.0F, 5.0F, 7.0F),
                PartPose.offsetAndRotation(2.0F, -0.5F, -3.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition rightThigh = root.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(26, 22).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(-1.6F, 15.0F, 1.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition rightShin = rightThigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(30, 30).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.6F, 0.0F, 0.0F));
        PartDefinition rightFoot = rightShin.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(46, 30).addBox(-1.0F, 0.0F, -2.5F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 4.3F, 0.0F, -0.25F, 0.0F, 0.0F));
        PartDefinition leftThigh = root.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(36, 22).addBox(-1.0F, -1.0F, -1.5F, 2.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(1.6F, 15.0F, 1.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition leftShin = leftThigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(34, 30).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.6F, 0.0F, 0.0F));
        PartDefinition leftFoot = leftShin.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(0, 37).addBox(-1.0F, 0.0F, -2.5F, 2.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 4.3F, 0.0F, -0.25F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private BuitreraptorMesh() {
    }
}
