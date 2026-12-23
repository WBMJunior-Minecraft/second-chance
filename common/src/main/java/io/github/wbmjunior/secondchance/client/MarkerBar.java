package io.github.wbmjunior.secondchance.client;

import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.net.MarkerPayload;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The grave skull above the hotbar, standing in for 26.x's locator bar. The skull sits on the experience bar's row and
 * slides left and right as you turn; straight ahead is the middle, and it leaves the bar when the grave is more than
 * 60 degrees to the side. A small arrow says when the grave is above or below what you see. Client thread only.
 */
public final class MarkerBar {
    private static final ResourceLocation SKULL = SecondChance.id("hud/locator_bar_dot/grave");
    private static final int WIDTH = 182, HEIGHT = 5, SKULL_SIZE = 9;
    /** How far to each side a marker still shows, in degrees. */
    private static final float SPREAD = 60;

    private static final Map<UUID, BlockPos> MARKERS = new LinkedHashMap<>();

    private MarkerBar() {}

    public static void receive(MarkerPayload payload) {
        if (payload.pos().isPresent()) MARKERS.put(payload.id(), payload.pos().get());
        else MARKERS.remove(payload.id());
    }

    /** Leaving or joining a world: whatever the last one showed is gone. */
    public static void reset() {
        MARKERS.clear();
    }

    /** The markers shown right now. For tests. */
    public static Map<UUID, BlockPos> shown() {
        return Map.copyOf(MARKERS);
    }

    public static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (MARKERS.isEmpty() || mc.player == null || mc.gameMode == null) return;
        int left = (graphics.guiWidth() - WIDTH) / 2;
        int top = graphics.guiHeight() - 32 + 3;
        // Survival has the experience bar here and a horse its jump bar. With neither, the skull gets a plain track.
        if (!mc.gameMode.hasExperience() && mc.player.jumpableVehicle() == null) {
            graphics.fill(left + 1, top, left + WIDTH - 1, top + HEIGHT, 0x90000000);
            graphics.fill(left, top + 1, left + WIDTH, top + HEIGHT - 1, 0x60000000);
        }
        Camera camera = mc.gameRenderer.getMainCamera();
        for (BlockPos pos : MARKERS.values()) {
            Vec3 to = Vec3.atCenterOf(pos).subtract(camera.getPosition());
            float side = side(to, camera.getYRot());
            if (Math.abs(side) > SPREAD) continue;
            int x = Mth.ceil((graphics.guiWidth() - SKULL_SIZE) / 2.0F) + offset(side);
            graphics.blitSprite(SKULL, x, top - 2, SKULL_SIZE, SKULL_SIZE);
            int height = height(to, camera.getXRot(), mc.options.fov().get());
            if (height != 0) arrow(graphics, x + SKULL_SIZE / 2, height > 0 ? top - 6 : top + 9, height > 0);
        }
    }

    /** Degrees from the middle of the view to the target: negative is left, positive is right. */
    static float side(Vec3 to, float yaw) {
        if (to.x * to.x + to.z * to.z < 1.0E-4) return 0;
        float target = (float) Math.toDegrees(Mth.atan2(to.z, to.x)) - 90;
        return Mth.wrapDegrees(target - yaw);
    }

    /** Pixels from the middle of the bar for a marker this many degrees to the side. */
    static int offset(float side) {
        return (int) (side * (WIDTH - SKULL_SIZE) / 2 / SPREAD);
    }

    /** 1 when the target is above the top of the view, -1 when it is below the bottom, 0 when it is level with it. */
    static int height(Vec3 to, float pitch, double fov) {
        double up = Math.toDegrees(Math.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)));
        double fromMiddle = up + pitch;
        return fromMiddle > fov / 2 ? 1 : fromMiddle < -fov / 2 ? -1 : 0;
    }

    /** A 5 by 3 arrow with a dark edge, {@code x} being its middle column. */
    private static void arrow(GuiGraphics graphics, int x, int y, boolean up) {
        for (int row = 0; row < 3; row++) {
            int half = up ? row : 2 - row;
            graphics.fill(x - half - 1, y + row, x + half + 2, y + row + 1, 0xFF000000);
            graphics.fill(x - half, y + row, x + half + 1, y + row + 1, 0xFFFFFFFF);
        }
    }
}
