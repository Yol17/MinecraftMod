package io.github.yol17.finalera.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generado por tools/generar_criaturas.py: no editar a mano. */
public final class VincelestesMesh {
    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -2.5F, -5.0F, 5.0F, 5.0F, 6.0F)
                        .texOffs(22, 0).addBox(-3.0F, -3.0F, 0.0F, 6.0F, 6.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 19.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(44, 0).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 4.0F, 4.0F)
                        .texOffs(0, 18).addBox(-1.0F, 0.0F, -6.5F, 2.0F, 2.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, -4.5F, 0.1F, 0.0F, 0.0F));
        PartDefinition ears = head.addOrReplaceChild("ears", CubeListBuilder.create()
                        .texOffs(10, 18).addBox(-2.5F, -1.5F, 0.0F, 2.0F, 2.0F, 1.0F)
                        .texOffs(16, 18).addBox(0.5F, -1.5F, 0.0F, 2.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, -1.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 11).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F)
                        .texOffs(34, 11).addBox(-0.5F, -0.5F, 5.0F, 1.0F, 1.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, 4.5F, -0.25F, 0.0F, 0.0F));
        PartDefinition rightFrontLeg = root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(46, 11).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.5F, 2.0F),
                PartPose.offsetAndRotation(-2.0F, 20.5F, -3.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftFrontLeg = root.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .texOffs(54, 11).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.5F, 2.0F),
                PartPose.offsetAndRotation(2.0F, 20.5F, -3.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition rightHindLeg = root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(14, 11).addBox(-1.0F, 0.0F, -1.5F, 2.0F, 4.0F, 3.0F),
                PartPose.offsetAndRotation(-2.3F, 20.0F, 3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftHindLeg = root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .texOffs(24, 11).addBox(-1.0F, 0.0F, -1.5F, 2.0F, 4.0F, 3.0F),
                PartPose.offsetAndRotation(2.3F, 20.0F, 3.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private VincelestesMesh() {
    }
}
