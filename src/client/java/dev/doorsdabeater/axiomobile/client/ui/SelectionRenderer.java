package dev.doorsdabeater.axiomobile.client.ui;

import dev.doorsdabeater.axiomobile.editor.BlockRegion;
import dev.doorsdabeater.axiomobile.editor.EditorSession;\nimport dev.doorsdabeater.axiomobile.editor.SelectionMask;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.Vec3;

/** Camera-relative selection and corner gizmos, submitted through Minecraft's render queue. */
public final class SelectionRenderer {
    private SelectionRenderer() {}

    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            Minecraft client = Minecraft.getInstance();
            if (client.level == null || client.player == null) return;
            if (!(context.submitNodeCollector() instanceof OrderedSubmitNodeCollector queue)) return;

            EditorSession session = EditorSession.getInstance();
            var pose = context.poseStack();
            if (pose == null) return;
            Vec3 camera = client.gameRenderer.mainCamera().position();

            SelectionMask mask = session.selectionMask();
            if (mask != null) {
                int rendered = 0;
                for (BlockPos block : mask.blocks()) {
                    if (mask.contains(block.getX() + 1, block.getY(), block.getZ())
                        && mask.contains(block.getX() - 1, block.getY(), block.getZ())
                        && mask.contains(block.getX(), block.getY() + 1, block.getZ())
                        && mask.contains(block.getX(), block.getY() - 1, block.getZ())
                        && mask.contains(block.getX(), block.getY(), block.getZ() + 1)
                        && mask.contains(block.getX(), block.getY(), block.getZ() - 1)) continue;
                    if (rendered++ >= 4096) break;
                    pose.pushPose();
                    pose.translate(block.getX() - camera.x, block.getY() - camera.y, block.getZ() - camera.z);
                    queue.submitShapeOutline(pose, Shapes.block(), RenderTypes.lines(),
                        0xFF4DABFF, 1.5F, false);
                    pose.popPose();
                }
            } else {
                BlockRegion region = session.selection();
                if (region != null) {
                    pose.pushPose();
                    pose.translate(region.minX() - camera.x, region.minY() - camera.y, region.minZ() - camera.z);
                    double sx = region.maxX() - region.minX() + 1.0;
                    double sy = region.maxY() - region.minY() + 1.0;
                    double sz = region.maxZ() - region.minZ() + 1.0;
                    queue.submitShapeOutline(pose, Shapes.box(0, 0, 0, sx, sy, sz),
                        RenderTypes.lines(), 0xFF4DABFF, 2.0F, false);
                    pose.popPose();
                }
            }

            drawCorner(queue, pose, session.cornerA(), camera, 0xFF38E68A);
            drawCorner(queue, pose, session.cornerB(), camera, 0xFFFFB347);
        });
    }

    private static void drawCorner(OrderedSubmitNodeCollector queue,
                                   com.mojang.blaze3d.vertex.PoseStack pose,
                                   BlockPos corner, Vec3 camera, int color) {
        if (corner == null) return;
        pose.pushPose();
        pose.translate(corner.getX() - camera.x, corner.getY() - camera.y, corner.getZ() - camera.z);
        queue.submitShapeOutline(pose, Shapes.block(), RenderTypes.lines(), color, 3.0F, false);
        pose.popPose();
    }
}
