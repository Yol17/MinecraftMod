package io.github.yol17.finalera.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generado por tools/generar_criaturas.py: no editar a mano. */
public final class YaminuechelysMesh {
    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -2.0F, -6.0F, 10.0F, 3.0F, 12.0F)
                        .texOffs(0, 15).addBox(-3.0F, -3.0F, -4.0F, 6.0F, 1.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 21.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(28, 15).addBox(-1.0F, -1.0F, -6.0F, 2.0F, 2.0F, 6.0F)
                        .texOffs(44, 15).addBox(-1.5F, -1.5F, -9.0F, 3.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -5.5F, -0.12F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(48, 24).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 5.5F, -0.1F, 0.0F, 0.0F));
        PartDefinition rightFrontLeg = root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(-2.5F, 0.0F, -1.5F, 3.0F, 2.5F, 3.0F),
                PartPose.offsetAndRotation(-4.5F, 21.5F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftFrontLeg = root.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .texOffs(12, 24).addBox(-0.5F, 0.0F, -1.5F, 3.0F, 2.5F, 3.0F),
                PartPose.offsetAndRotation(4.5F, 21.5F, -4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition rightHindLeg = root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(24, 24).addBox(-2.5F, 0.0F, -1.5F, 3.0F, 2.5F, 3.0F),
                PartPose.offsetAndRotation(-4.5F, 21.5F, 4.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftHindLeg = root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .texOffs(36, 24).addBox(-0.5F, 0.0F, -1.5F, 3.0F, 2.5F, 3.0F),
                PartPose.offsetAndRotation(4.5F, 21.5F, 4.0F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private YaminuechelysMesh() {
    }
}
