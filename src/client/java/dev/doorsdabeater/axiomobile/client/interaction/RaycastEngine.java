package dev.doorsdabeater.axiomobile.client.interaction;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.BlockHitResult;

/** Projects GUI-space coordinates into a world ray from the player's eyes. */
public final class RaycastEngine {
    public RaycastResult updateAtScreenPos(Minecraft client, long tick, double x, double y,
            double width, double height, double fov) {
        if (client == null || client.player == null || client.level == null ||
                width <= 0 || height <= 0) return new RaycastResult(false, null);
        double yaw = Math.toRadians(client.player.getYRot());
        double pitch = Math.toRadians(client.player.getXRot());
        double sy = Math.sin(yaw), cy = Math.cos(yaw);
        double sp = Math.sin(pitch), cp = Math.cos(pitch);
        double scale = Math.tan(Math.toRadians(Math.max(1, Math.min(179, fov))) / 2);
        double horizontal = (2 * x / width - 1) * width / height * scale;
        double vertical = (1 - 2 * y / height) * scale;
        Vec3 forward = new Vec3(-sy * cp, -sp, cy * cp);
        Vec3 right = new Vec3(-cy, 0, -sy);
        Vec3 up = new Vec3(-sy * sp, cp, cy * sp);
        Vec3 direction = forward.add(right.scale(horizontal)).add(up.scale(vertical)).normalize();
        Vec3 start = client.player.getEyePosition();
        Vec3 end = start.add(direction.scale(64));
        BlockHitResult hit = client.level.clip(new ClipContext(start, end,
            ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, client.player));
        return hit.getType() == HitResult.Type.BLOCK
            ? new RaycastResult(true, hit.getBlockPos()) : new RaycastResult(false, null);
    }
}
