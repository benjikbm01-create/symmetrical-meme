package com.starhaven.client.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starhaven.ship.SkylarkEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;

import java.util.List;

/**
 * Box model of a crewed spacecraft exterior, baked from {@link ShipGeometry}. The pose (landing-gear retraction and
 * plume length) is driven by {@link SpacecraftRenderer} from the entity's flight phase, not by {@link #setupAnim}.
 */
public class SpacecraftModel extends EntityModel<SkylarkEntity> {

    private final ModelPart hull;
    private final ModelPart gear;
    private final ModelPart plume;
    private final ModelPart glass;
    private final List<ModelPart> plumeJets;

    public SpacecraftModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.hull = root.getChild("hull");
        this.gear = root.getChild("gear");
        this.plume = root.getChild("plume");
        this.glass = root.getChild("glass");
        this.plumeJets = plume.getAllParts().filter(part -> part != plume).toList();
    }

    @Override
    public void setupAnim(SkylarkEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        // posed explicitly through pose(); ships have no limb animation
    }

    /**
     * @param gearRetraction how far the landing gear is drawn up into the hull, in texels (0 = deployed)
     * @param plumeLength    plume length multiplier (each jet scales about its nozzle)
     */
    public void pose(float gearRetraction, float plumeLength) {
        gear.y = -gearRetraction; // model space: -y is up
        float length = Math.max(0.01F, plumeLength);
        for (ModelPart jet : plumeJets) {
            jet.yScale = length;
        }
    }

    /** Hull and landing gear (the albedo pass). Plumes are never drawn here. */
    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        hull.render(poseStack, buffer, packedLight, packedOverlay, color);
        gear.render(poseStack, buffer, packedLight, packedOverlay, color);
    }

    /** Hull only: the emissive passes (windows, lights, strobes, nozzle throats) live on hull boxes. */
    public void renderHull(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        hull.render(poseStack, buffer, packedLight, packedOverlay, color);
    }

    /** Cockpit glass (windshield, side windows), for the translucent pass. */
    public void renderGlass(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        glass.render(poseStack, buffer, packedLight, packedOverlay, color);
    }

    /** Engine exhaust boxes, for the additive thrust pass. */
    public void renderPlume(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        plume.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
