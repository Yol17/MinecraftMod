package io.github.yol17.finalera.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generado por tools/generar_criaturas.py: no editar a mano. */
public final class AmargasaurusMesh {
    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-8.0F, -8.0F, -15.0F, 16.0F, 16.0F, 30.0F)
                        .texOffs(138, 0).addBox(-6.0F, -9.5F, -9.0F, 12.0F, 2.0F, 20.0F),
                PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition neck1 = body.addOrReplaceChild("neck1", CubeListBuilder.create()
                        .texOffs(202, 0).addBox(-4.0F, -4.0F, -11.0F, 8.0F, 8.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, -3.0F, -13.0F, -0.5F, 0.0F, 0.0F));
        PartDefinition neck2 = neck1.addOrReplaceChild("neck2", CubeListBuilder.create()
                        .texOffs(96, 46).addBox(-3.0F, -3.0F, -10.0F, 6.0F, 6.0F, 11.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -10.0F, -0.25F, 0.0F, 0.0F));
        PartDefinition neck3 = neck2.addOrReplaceChild("neck3", CubeListBuilder.create()
                        .texOffs(208, 46).addBox(-2.5F, -2.5F, -9.0F, 5.0F, 5.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -9.0F, 0.2F, 0.0F, 0.0F));
        PartDefinition head = neck3.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 67).addBox(-3.0F, -3.5F, -6.0F, 6.0F, 6.0F, 8.0F)
                        .texOffs(74, 81).addBox(-2.5F, -0.5F, -11.0F, 5.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -8.5F, 0.5F, 0.0F, 0.0F));
        PartDefinition spines0 = body.addOrReplaceChild("spines0", CubeListBuilder.create()
                        .texOffs(94, 81).addBox(-2.5F, -7.0F, 0.0F, 1.0F, 7.0F, 1.0F)
                        .texOffs(98, 81).addBox(1.5F, -7.0F, 0.0F, 1.0F, 7.0F, 1.0F)
                        .texOffs(34, 81).addBox(-2.5F, -9.0F, -4.0F, 1.0F, 9.0F, 1.0F)
                        .texOffs(38, 81).addBox(1.5F, -9.0F, -4.0F, 1.0F, 9.0F, 1.0F)
                        .texOffs(18, 81).addBox(-2.5F, -11.0F, -8.0F, 1.0F, 11.0F, 1.0F)
                        .texOffs(22, 81).addBox(1.5F, -11.0F, -8.0F, 1.0F, 11.0F, 1.0F)
                        .texOffs(72, 67).addBox(-2.25F, -4.0F, -8.0F, 0.5F, 4.0F, 9.0F)
                        .texOffs(92, 67).addBox(1.75F, -4.0F, -8.0F, 0.5F, 4.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -7.5F, -6.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition spines1 = neck1.addOrReplaceChild("spines1", CubeListBuilder.create()
                        .texOffs(28, 67).addBox(-2.5F, -13.0F, 0.0F, 1.0F, 13.0F, 1.0F)
                        .texOffs(32, 67).addBox(1.5F, -13.0F, 0.0F, 1.0F, 13.0F, 1.0F)
                        .texOffs(238, 46).addBox(-2.5F, -14.0F, -4.0F, 1.0F, 14.0F, 1.0F)
                        .texOffs(242, 46).addBox(1.5F, -14.0F, -4.0F, 1.0F, 14.0F, 1.0F)
                        .texOffs(36, 67).addBox(-2.5F, -13.0F, -8.0F, 1.0F, 13.0F, 1.0F)
                        .texOffs(40, 67).addBox(1.5F, -13.0F, -8.0F, 1.0F, 13.0F, 1.0F)
                        .texOffs(112, 67).addBox(-2.25F, -4.0F, -8.0F, 0.5F, 4.0F, 9.0F)
                        .texOffs(132, 67).addBox(1.75F, -4.0F, -8.0F, 0.5F, 4.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -3.5F, -1.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition spines2 = neck2.addOrReplaceChild("spines2", CubeListBuilder.create()
                        .texOffs(152, 67).addBox(-2.5F, -12.0F, 0.0F, 1.0F, 12.0F, 1.0F)
                        .texOffs(156, 67).addBox(1.5F, -12.0F, 0.0F, 1.0F, 12.0F, 1.0F)
                        .texOffs(26, 81).addBox(-2.5F, -11.0F, -4.0F, 1.0F, 11.0F, 1.0F)
                        .texOffs(30, 81).addBox(1.5F, -11.0F, -4.0F, 1.0F, 11.0F, 1.0F)
                        .texOffs(42, 81).addBox(-2.5F, -9.0F, -8.0F, 1.0F, 9.0F, 1.0F)
                        .texOffs(46, 81).addBox(1.5F, -9.0F, -8.0F, 1.0F, 9.0F, 1.0F)
                        .texOffs(160, 67).addBox(-2.25F, -4.0F, -8.0F, 0.5F, 4.0F, 9.0F)
                        .texOffs(180, 67).addBox(1.75F, -4.0F, -8.0F, 0.5F, 4.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -2.5F, -1.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition spines3 = neck3.addOrReplaceChild("spines3", CubeListBuilder.create()
                        .texOffs(102, 81).addBox(-2.5F, -7.0F, 0.0F, 1.0F, 7.0F, 1.0F)
                        .texOffs(106, 81).addBox(1.5F, -7.0F, 0.0F, 1.0F, 7.0F, 1.0F)
                        .texOffs(198, 81).addBox(-2.5F, -5.0F, -4.0F, 1.0F, 5.0F, 1.0F)
                        .texOffs(202, 81).addBox(1.5F, -5.0F, -4.0F, 1.0F, 5.0F, 1.0F)
                        .texOffs(50, 81).addBox(-2.25F, -4.0F, -4.0F, 0.5F, 4.0F, 5.0F)
                        .texOffs(62, 81).addBox(1.75F, -4.0F, -4.0F, 0.5F, 4.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, -1.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition tail1 = body.addOrReplaceChild("tail1", CubeListBuilder.create()
                        .texOffs(92, 0).addBox(-5.0F, -5.0F, 0.0F, 10.0F, 10.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 13.5F, -0.15F, 0.0F, 0.0F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(56, 46).addBox(-3.5F, -3.5F, 0.0F, 7.0F, 7.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 12.0F, -0.05F, 0.0F, 0.0F));
        PartDefinition tail3 = tail2.addOrReplaceChild("tail3", CubeListBuilder.create()
                        .texOffs(130, 46).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 13.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 12.0F, 0.08F, 0.0F, 0.0F));
        PartDefinition tail4 = tail3.addOrReplaceChild("tail4", CubeListBuilder.create()
                        .texOffs(44, 67).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 12.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 12.0F, 0.08F, 0.0F, 0.0F));
        PartDefinition rightFrontLeg = root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(164, 46).addBox(-2.5F, -3.0F, -3.0F, 5.0F, 10.0F, 6.0F),
                PartPose.offsetAndRotation(-5.8F, 8.0F, -10.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftFrontLeg = root.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .texOffs(186, 46).addBox(-2.5F, -3.0F, -3.0F, 5.0F, 10.0F, 6.0F),
                PartPose.offsetAndRotation(5.8F, 8.0F, -10.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition rightFrontShin = rightFrontLeg.addOrReplaceChild("right_front_shin", CubeListBuilder.create()
                        .texOffs(200, 67).addBox(-2.0F, 0.0F, -2.5F, 4.0F, 8.0F, 5.0F)
                        .texOffs(110, 81).addBox(-2.5F, 7.5F, -3.5F, 5.0F, 2.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftFrontShin = leftFrontLeg.addOrReplaceChild("left_front_shin", CubeListBuilder.create()
                        .texOffs(218, 67).addBox(-2.0F, 0.0F, -2.5F, 4.0F, 8.0F, 5.0F)
                        .texOffs(132, 81).addBox(-2.5F, 7.5F, -3.5F, 5.0F, 2.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 6.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition rightHindLeg = root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(0, 46).addBox(-3.0F, -4.0F, -4.0F, 6.0F, 13.0F, 8.0F),
                PartPose.offsetAndRotation(-5.3F, 6.0F, 9.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftHindLeg = root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .texOffs(28, 46).addBox(-3.0F, -4.0F, -4.0F, 6.0F, 13.0F, 8.0F),
                PartPose.offsetAndRotation(5.3F, 6.0F, 9.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition rightHindShin = rightHindLeg.addOrReplaceChild("right_hind_shin", CubeListBuilder.create()
                        .texOffs(236, 67).addBox(-2.0F, 0.0F, -2.5F, 4.0F, 8.0F, 5.0F)
                        .texOffs(154, 81).addBox(-2.5F, 7.5F, -3.5F, 5.0F, 2.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 8.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftHindShin = leftHindLeg.addOrReplaceChild("left_hind_shin", CubeListBuilder.create()
                        .texOffs(0, 81).addBox(-2.0F, 0.0F, -2.5F, 4.0F, 8.0F, 5.0F)
                        .texOffs(176, 81).addBox(-2.5F, 7.5F, -3.5F, 5.0F, 2.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 8.5F, 0.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    private AmargasaurusMesh() {
    }
}
