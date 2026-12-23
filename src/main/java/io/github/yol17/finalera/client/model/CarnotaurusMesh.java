package io.github.yol17.finalera.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generado por tools/generar_criaturas.py: no editar a mano. */
public final class CarnotaurusMesh {
    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.5F, -7.0F, -13.0F, 13.0F, 15.0F, 24.0F),
                PartPose.offsetAndRotation(0.0F, -3.0F, 2.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(60, 39).addBox(-4.0F, -4.5F, -11.0F, 8.0F, 9.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, -11.0F, -0.75F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(38, 62).addBox(-4.5F, -5.0F, -7.0F, 9.0F, 8.0F, 9.0F)
                        .texOffs(70, 82).addBox(-3.5F, -3.5F, -14.0F, 7.0F, 6.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, -0.5F, -10.0F, 0.75F, 0.0F, 0.0F));
        PartDefinition horns = head.addOrReplaceChild("horns", CubeListBuilder.create()
                        .texOffs(104, 97).addBox(-6.5F, -2.0F, -1.5F, 3.0F, 3.0F, 3.0F)
                        .texOffs(16, 107).addBox(-7.5F, -4.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                        .texOffs(116, 97).addBox(3.5F, -2.0F, -1.5F, 3.0F, 3.0F, 3.0F)
                        .texOffs(24, 107).addBox(5.5F, -4.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -5.0F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition teeth = head.addOrReplaceChild("teeth", CubeListBuilder.create()
                        .texOffs(76, 97).addBox(-3.0F, 0.0F, -13.5F, 6.0F, 1.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 2.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 82).addBox(-3.0F, 0.0F, -12.5F, 6.0F, 2.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.06F, 0.0F, 0.0F));
        PartDefinition rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 107).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(-6.0F, 3.0F, -10.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition leftArm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(8, 107).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(6.0F, 3.0F, -10.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition tail1 = body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(74, 0).addBox(-4.5F, -4.5F, 0.0F, 9.0F, 10.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 9.5F, -0.05F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(0, 62).addBox(-3.0F, -3.5F, 0.0F, 6.0F, 7.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 12.0F, 0.03F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(74, 62).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 12.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition tail4 = tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(100, 82).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 11.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 12.0F, 0.05F, 0.0F, 0.0F));
        PartDefinition rightThigh = root.addOrReplaceChild("right_thigh", CubeListBuilder.create()
                        .texOffs(0, 39).addBox(-3.0F, -4.0F, -4.5F, 6.0F, 14.0F, 9.0F),
                PartPose.offsetAndRotation(-5.5F, 0.0F, 3.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition leftThigh = root.addOrReplaceChild("left_thigh", CubeListBuilder.create()
                        .texOffs(30, 39).addBox(-3.0F, -4.0F, -4.5F, 6.0F, 14.0F, 9.0F),
                PartPose.offsetAndRotation(5.5F, 0.0F, 3.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition rightShin = rightThigh.addOrReplaceChild("right_shin", CubeListBuilder.create()
                        .texOffs(38, 82).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 11.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 9.0F, -1.0F, 0.75F, 0.0F, 0.0F));
        PartDefinition leftShin = leftThigh.addOrReplaceChild("left_shin", CubeListBuilder.create()
                        .texOffs(54, 82).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 11.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 9.0F, -1.0F, 0.75F, 0.0F, 0.0F));
        PartDefinition rightAnkle = rightShin.addOrReplaceChild("right_ankle", CubeListBuilder.create()
                        .texOffs(0, 97).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 7.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 9.5F, 0.5F, -0.65F, 0.0F, 0.0F));
        PartDefinition leftAnkle = leftShin.addOrReplaceChild("left_ankle", CubeListBuilder.create()
                        .texOffs(12, 97).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 7.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 9.5F, 0.5F, -0.65F, 0.0F, 0.0F));
        PartDefinition rightFoot = rightAnkle.addOrReplaceChild("right_foot", CubeListBuilder.create()
                        .texOffs(24, 97).addBox(-2.5F, 0.0F, -6.0F, 5.0F, 2.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 5.5F, 0.0F, 0.25F, 0.0F, 0.0F));
        PartDefinition leftFoot = leftAnkle.addOrReplaceChild("left_foot", CubeListBuilder.create()
                        .texOffs(50, 97).addBox(-2.5F, 0.0F, -6.0F, 5.0F, 2.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 5.5F, 0.0F, 0.25F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    private CarnotaurusMesh() {
    }
}
