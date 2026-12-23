package io.github.wbmjunior.secondchance.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.wbmjunior.secondchance.compat.ClientMc;
import io.github.wbmjunior.secondchance.grave.GraveBlock;
import io.github.wbmjunior.secondchance.grave.GraveBlockEntity;
import net.minecraft.client.model.object.skull.SkullModelBase;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.blockentity.state.SkullBlockRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the grave as its owner's head, the same way a placed player head is drawn, with the owner's name above it. */
public class GraveRenderer implements BlockEntityRenderer<GraveBlockEntity, GraveRenderer.State> {
    private final SkullModelBase model;
    private final PlayerSkinRenderCache skins;

    public GraveRenderer(BlockEntityRendererProvider.Context context) {
        this.model = SkullBlockRenderer.createModel(context.entityModelSet(), SkullBlock.Types.PLAYER);
        this.skins = context.playerSkinRenderCache();
    }

    /** Where the owner's name floats: centered, a little above the top of the head (the name tag adds half a block). */
    private static final Vec3 LABEL_AT = new Vec3(0.5, 0.25, 0.5);

    /** A head's render state plus the floating "Grave of <name>" text. */
    public static class State extends SkullBlockRenderState {
        public @Nullable Component label;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(GraveBlockEntity grave, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(grave, state, partialTicks, camera, breakProgress);
        state.animationProgress = 0.0F;
        state.transformation = SkullBlockRenderer.TRANSFORMATIONS.freeTransformations(grave.getBlockState().getValue(GraveBlock.ROTATION));
        state.skullType = SkullBlock.Types.PLAYER;
        ResolvableProfile owner = grave.owner();
        state.renderType = owner != null ? skins.getOrDefault(owner).renderType() : SkullBlockRenderer.getSkullRenderType(SkullBlock.Types.PLAYER, null);
        state.label = grave.label();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.mulPose(state.transformation);
        SkullBlockRenderer.submitSkull(state.animationProgress, poseStack, collector, state.lightCoords, model, state.renderType, 0, state.breakProgress);
        poseStack.popPose();
        // Drawn like a player's name tag: faces the camera, readable through blocks, faint when hidden.
        if (state.label != null) ClientMc.nameTag(collector, poseStack, LABEL_AT, state.label, state.lightCoords, state.blockPos, camera);
    }
}
