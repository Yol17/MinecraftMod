package io.github.yol17.finalera.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generado por tools/generar_criaturas.py: no editar a mano. */
public final class PatagoniaemysMesh {
    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-7.0F, -4.0F, -8.0F, 14.0F, 6.0F, 16.0F)
                        .texOffs(60, 0).addBox(-5.0F, -7.0F, -6.0F, 10.0F, 3.0F, 12.0F),
                PartPose.offsetAndRotation(0.0F, 18.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(82, 22).addBox(-2.0F, -1.5F, -3.0F, 4.0F, 4.0F, 4.0F)
                        .texOffs(104, 0).addBox(-3.0F, -3.0F, -8.0F, 6.0F, 5.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -7.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition horns = head.addOrReplaceChild("horns", CubeListBuilder.create()
                        .texOffs(98, 22).addBox(-4.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F)
                        .texOffs(106, 22).addBox(2.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -3.0F, -3.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(64, 22).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 3.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 7.5F, -0.2F, 0.0F, 0.0F));
        PartDefinition rightFrontLeg = root.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.5F, 4.0F),
                PartPose.offsetAndRotation(-5.5F, 18.5F, -5.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftFrontLeg = root.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                        .texOffs(16, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.5F, 4.0F),
                PartPose.offsetAndRotation(5.5F, 18.5F, -5.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition rightHindLeg = root.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                        .texOffs(32, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.5F, 4.0F),
                PartPose.offsetAndRotation(-5.5F, 18.5F, 5.5F, 0.0F, 0.0F, 0.0F));
        PartDefinition leftHindLeg = root.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                        .texOffs(48, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.5F, 4.0F),
                PartPose.offsetAndRotation(5.5F, 18.5F, 5.5F, 0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    private PatagoniaemysMesh() {
    }
}
