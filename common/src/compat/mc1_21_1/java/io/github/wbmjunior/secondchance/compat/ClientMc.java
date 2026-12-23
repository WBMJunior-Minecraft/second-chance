package io.github.wbmjunior.secondchance.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Client-only game names that differ from 26.x. Kept apart from {@link Mc} so servers never load it. */
public final class ClientMc {
    /** Name tags disappear beyond 64 blocks, as vanilla's do. */
    private static final double MAX_DISTANCE_SQ = 64 * 64;

    private ClientMc() {}

    /** Draws a name tag that faces the camera and shows faintly through blocks. */
    public static void nameTag(MultiBufferSource buffers, PoseStack pose, Vec3 at, Component text, int light, BlockPos block) {
        Minecraft mc = Minecraft.getInstance();
        var camera = mc.getEntityRenderDispatcher().camera;
        if (camera == null || camera.getPosition().distanceToSqr(Vec3.atLowerCornerOf(block).add(at)) > MAX_DISTANCE_SQ) return;
        pose.pushPose();
        pose.translate(at.x, at.y + 0.5, at.z);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(0.025F, -0.025F, 0.025F);
        Matrix4f matrix = pose.last().pose();
        int background = (int) (mc.options.getBackgroundOpacity(0.25F) * 255.0F) << 24;
        float x = -mc.font.width(text) / 2.0F;
        mc.font.drawInBatch(text, x, 0, 0x20FFFFFF, false, matrix, buffers, Font.DisplayMode.SEE_THROUGH, background, light);
        mc.font.drawInBatch(text, x, 0, 0xFFFFFFFF, false, matrix, buffers, Font.DisplayMode.NORMAL, 0, light);
        pose.popPose();
    }
}
