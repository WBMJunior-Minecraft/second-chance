package io.github.wbmjunior.secondchance.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.wbmjunior.secondchance.compat.ClientMc;
import io.github.wbmjunior.secondchance.grave.GraveBlock;
import io.github.wbmjunior.secondchance.grave.GraveBlockEntity;
import net.minecraft.client.model.SkullModel;
import net.minecraft.client.model.SkullModelBase;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.Vec3;

/** Draws the grave as its owner's head, the same way a placed player head is drawn, with the owner's name above it. */
public class GraveRenderer implements BlockEntityRenderer<GraveBlockEntity> {
    /** Where the owner's name floats: centered, a little above the top of the head (the name tag adds half a block). */
    private static final Vec3 LABEL_AT = new Vec3(0.5, 0.25, 0.5);

    private final SkullModelBase model;

    public GraveRenderer(BlockEntityRendererProvider.Context context) {
        this.model = new SkullModel(context.bakeLayer(ModelLayers.PLAYER_HEAD));
    }

    @Override
    public void render(GraveBlockEntity grave, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        float yaw = RotationSegment.convertToDegrees(grave.getBlockState().getValue(GraveBlock.ROTATION));
        SkullBlockRenderer.renderSkull(null, yaw, 0.0F, poseStack, buffers, light, model,
                SkullBlockRenderer.getRenderType(SkullBlock.Types.PLAYER, grave.owner()));
        // Drawn like a player's name tag: faces the camera, readable through blocks, faint when hidden.
        Component label = grave.label();
        if (label != null) ClientMc.nameTag(buffers, poseStack, LABEL_AT, label, light, grave.getBlockPos());
    }
}
