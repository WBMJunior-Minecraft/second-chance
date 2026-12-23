package io.github.wbmjunior.secondchance.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** Client-only game names that changed between 26.x versions. Kept apart from {@link Mc} so servers never load it. */
public final class ClientMc {
    private ClientMc() {}

    /** Queues a name tag that faces the camera and shows faintly through blocks. */
    public static void nameTag(SubmitNodeCollector collector, PoseStack pose, Vec3 at, Component text, int light, BlockPos block, CameraRenderState camera) {
        double distanceSq = camera.pos.distanceToSqr(Vec3.atLowerCornerOf(block).add(at));
        collector.submitNameTag(pose, at, 0, text, true, light, distanceSq, camera);
    }
}
