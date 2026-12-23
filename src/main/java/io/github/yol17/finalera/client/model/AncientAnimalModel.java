package io.github.yol17.finalera.client.model;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.AncientAnimal;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Sirve para cualquier cuadrúpedo chico con las mismas partes. */
public class AncientAnimalModel extends HierarchicalModel<AncientAnimal> {
    private static final String[] LEGS = {"right_front_leg", "left_front_leg", "right_hind_leg", "left_hind_leg"};
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart[] legs = new ModelPart[4];

    public AncientAnimalModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        tail = body.getChild("tail");
        for (int i = 0; i < 4; i++) {
            legs[i] = root.getChild(LEGS[i]);
        }
    }

    public static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, name), "main");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(AncientAnimal entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (entity.isHiding()) {
            // Metida en el caparazón.
            body.y += 3.0F;
            head.z += 4.0F;
            for (ModelPart leg : legs) {
                leg.visible = false;
            }
            return;
        }
        for (int i = 0; i < 4; i++) {
            legs[i].visible = true;
            legs[i].xRot = Mth.cos(limbSwing * 1.1F + (i == 0 || i == 3 ? 0.0F : Mth.PI)) * 1.1F * limbSwingAmount;
        }
        head.yRot = headYaw * Mth.DEG_TO_RAD * 0.8F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.8F;
        tail.yRot = Mth.sin(age * 0.1F) * 0.15F + Mth.cos(limbSwing) * 0.3F * limbSwingAmount;
    }
}
