package dev.doorsdabeater.axiomobile.client.ui;

import dev.doorsdabeater.axiomobile.client.AxiomobileClient;
import dev.doorsdabeater.axiomobile.editor.BlockRegion;
import dev.doorsdabeater.axiomobile.editor.EditorHistory;
import dev.doorsdabeater.axiomobile.editor.EditorSession;
import dev.doorsdabeater.axiomobile.editor.EditorTool;
import dev.doorsdabeater.axiomobile.editor.SelectionMask;
import dev.doorsdabeater.axiomobile.io.SchematicData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import java.util.ArrayList;
import java.util.List;

/**
 * Responsive Axiomobile editor shell.
 *
 * The visual language is an original, compact desktop-editor-inspired layout:
 * dark layered surfaces, a blue active-tool accent, and a dedicated command bar.
 */
public final class EditorScreen extends Screen {
    // Only expose tools that currently execute real editor operations. Prototype tools
    // stay out of the palette until their interaction and server operation are complete.
    private static final EditorTool[] TOOLS = {
        EditorTool.SELECT, EditorTool.BOX_SELECT, EditorTool.LASSO, EditorTool.MOVE, EditorTool.ROTATE,
        EditorTool.RESIZE, EditorTool.STACK, EditorTool.MIRROR, EditorTool.DUPLICATE,
        EditorTool.COPY, EditorTool.PASTE, EditorTool.BRUSH, EditorTool.PAINT,
        EditorTool.SCULPT, EditorTool.SMOOTH, EditorTool.FILL, EditorTool.REPLACE, EditorTool.EYEDROPPER,
        EditorTool.TERRAIN
    };

    private static final int HEADER_HEIGHT = 38;
    private static final int FOOTER_HEIGHT = 28;
    private static final int TILE_GAP = 7;

    private int scrollOffset;
    private int actionScrollOffset;
    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelHeight;
    private int tileHeight;
    private int tileWidth;
    private int columns;
    private int undoLeft;
    private int redoLeft;
    private int closeLeft;
    private int commandY;
    private int settingMinusLeft;
    private int settingPlusLeft;
    private int settingBlockLeft;
    private int settingY;
    private int settingValueY;
    private String notice = "Ready";
    private boolean lassoDragging;
    private final List<ScreenPoint> lassoScreenPoints = new ArrayList<>();
    private final List<SelectionMask.Point> projectedLassoPoints = new ArrayList<>();
    private int lassoPlaneY;
    private record ScreenPoint(double x, double y) {}
    private int actionLeft;
    private int actionWidth;
    private int actionHeight;
    private int actionTop;
    private static final String[] ACTION_LABELS = {"MARK A", "MARK B", "COPY", "CUT", "PASTE", "ROTATE", "MIRROR X", "DUPLICATE"};
    private static final String[] ACTION_COMMANDS = {"", "", "axm copy", "axm cut",
        "axm paste", "axm rotate", "axm mirror x", "axm duplicate 0 0 4"};

    public EditorScreen() {
        super(Component.literal("Axiomobile Editor"));
    }

    @Override
    protected void init() {
        recalculateLayout();
    }

    private void recalculateLayout() {
        int margin = UiScale.margin(width, height);
        panelWidth = Math.min(UiScale.panelWidth(width), Math.max(180, width - margin * 2));
        panelHeight = Math.min(UiScale.panelHeight(height), Math.max(120, height - margin * 2));
        panelLeft = (width - panelWidth) / 2;
        panelTop = (height - panelHeight) / 2;

        int available = panelWidth - 24;
        columns = 2;
        int toolAreaWidth = Math.max(120, available / 2 - 8);
        tileWidth = Math.max(54, (toolAreaWidth - (columns - 1) * TILE_GAP) / columns);
        actionLeft = panelLeft + 14 + toolAreaWidth + 12;
        actionWidth = Math.max(48, (panelLeft + panelWidth - actionLeft - 14 - TILE_GAP) / 2);
        tileHeight = UiScale.clamp(UiScale.touchTarget(width, height), 34, 46);
        settingY = panelTop + HEADER_HEIGHT + 27;
        settingValueY = settingY + 23;
        settingMinusLeft = actionLeft + Math.max(0, actionWidth - 50);
        settingPlusLeft = settingMinusLeft + 25;
        settingBlockLeft = actionLeft;
        actionTop = panelTop + HEADER_HEIGHT + 78;
        int actionBottom = panelTop + panelHeight - FOOTER_HEIGHT - 8;
        actionHeight = UiScale.clamp(tileHeight, 32, 48);

        commandY = panelTop + 7;
        closeLeft = panelLeft + panelWidth - 30;
        redoLeft = closeLeft - 49;
        undoLeft = redoLeft - 49;
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);
        recalculateLayout();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // Keep the world visible behind the editor.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        recalculateLayout();

        int right = panelLeft + panelWidth;
        int bottom = panelTop + panelHeight;
        int contentTop = panelTop + HEADER_HEIGHT + 12;
        int contentBottom = bottom - FOOTER_HEIGHT - 8;

        // Layered panel and header.
        graphics.fill(panelLeft, panelTop, right, bottom, 0xF0141925);
        graphics.fill(panelLeft, panelTop, right, panelTop + HEADER_HEIGHT, 0xFF242D40);
        graphics.fill(panelLeft, panelTop + HEADER_HEIGHT, right, panelTop + HEADER_HEIGHT + 1, 0xFF3A5275);
        graphics.text(font, "AXIOMOBILE", panelLeft + 13, panelTop + 8, 0xFFFFFFFF);
        graphics.text(font, "26.2  /  WORLD EDITOR", panelLeft + 104, panelTop + 8, 0xFFB8C7DE);

        // Undo and redo live in the command bar, not among the editing tools.
        // History lives on the authoritative server, so local client history is not a valid enabled-state source.
        drawCommandButton(graphics, undoLeft, commandY, "UNDO", true);
        drawCommandButton(graphics, redoLeft, commandY, "REDO", true);
        graphics.fill(closeLeft, commandY, closeLeft + 22, commandY + 22, 0xFF3B465B);
        graphics.centeredText(font, Component.literal("X"), closeLeft + 11, commandY + 7, 0xFFE7EDF7);

        // Split tool palette and contextual action inspector.
        graphics.fill(panelLeft + 8, contentTop - 5, right - 8, contentBottom, 0x66101823);
        graphics.fill(actionLeft - 8, contentTop - 5, right - 8, contentBottom, 0x331E2A3B);
        graphics.text(font, "TOOL OPTIONS", actionLeft, contentTop + 2, 0xFFB9C9E2);
        EditorSession optionSession = EditorSession.getInstance();
        EditorTool activeTool = optionSession.activeTool();
        boolean brushSetting = activeTool == EditorTool.BRUSH || activeTool == EditorTool.PAINT;
        boolean blockSetting = brushSetting || activeTool == EditorTool.SCULPT || activeTool == EditorTool.TERRAIN;
        if (blockSetting) {
            int settingRight = actionLeft + actionWidth * 2 + TILE_GAP;
            int settingMid = actionLeft + actionWidth + TILE_GAP / 2;
            graphics.fill(settingBlockLeft, settingY, settingRight, settingY + 19, 0xFF29364A);
            if (brushSetting) {
                graphics.fill(settingMid, settingY, settingMid + 1, settingY + 19, 0xFF536C8E);
            }
            graphics.text(font, "BLOCK  " + optionSession.brushBlock().replace("minecraft:", "").toUpperCase(),
                settingBlockLeft + 5, settingY + 6, 0xFFE0E9F7);
            if (brushSetting) {
                graphics.text(font, "SHAPE  " + (optionSession.cubeBrush() ? "CUBE" : "SPHERE"),
                    settingMid + 5, settingY + 6, 0xFFE0E9F7);
            }
        } else {
            graphics.text(font, "ACTIVE TOOL SETTINGS", settingBlockLeft, settingY + 6, 0xFF9EADC2);
        }
        String settingName;
        int settingValue;
        if (activeTool == EditorTool.STACK) {
            settingName = "COPIES";
            settingValue = optionSession.stackCount();
        } else if (activeTool == EditorTool.MOVE || activeTool == EditorTool.DUPLICATE
                || activeTool == EditorTool.MIRROR || activeTool == EditorTool.ROTATE
                || activeTool == EditorTool.RESIZE) {
            settingName = "OFFSET";
            settingValue = optionSession.transformDistance();
        } else if (activeTool == EditorTool.SCULPT || activeTool == EditorTool.TERRAIN) {
            settingName = "TERRAIN R";
            settingValue = optionSession.terrainRadius();
        } else if (activeTool == EditorTool.BRUSH || activeTool == EditorTool.PAINT) {
            settingName = "BRUSH R";
            settingValue = optionSession.brushRadius();
        } else if (activeTool == EditorTool.SELECT || activeTool == EditorTool.BOX_SELECT) {
            settingName = "SELECT";
            settingValue = 0;
        } else {
            settingName = "—";
            settingValue = 0;
        }
        if (hasNumericSetting(activeTool)) {
            graphics.fill(settingMinusLeft, settingValueY, settingMinusLeft + 21, settingValueY + 19, 0xFF35445C);
            graphics.centeredText(font, Component.literal("-"), settingMinusLeft + 10, settingValueY + 5, 0xFFFFFFFF);
            graphics.fill(settingPlusLeft, settingValueY, settingPlusLeft + 21, settingValueY + 19, 0xFF35445C);
            graphics.centeredText(font, Component.literal("+"), settingPlusLeft + 10, settingValueY + 5, 0xFFFFFFFF);
            graphics.text(font, settingName + " " + settingValue, actionLeft, settingValueY + 6, 0xFFD6E4F8);
        } else {
            graphics.text(font, settingName, actionLeft, settingValueY + 6, 0xFFD6E4F8);
        }
        if (activeTool == EditorTool.LASSO) {
            graphics.text(font, "SCREEN POINTS  " + lassoScreenPoints.size(), actionLeft, settingValueY + 24, 0xFF9EADC2);
        }
        String cornerA = optionSession.cornerA() == null ? "—" : optionSession.cornerA().toShortString();
        String cornerB = optionSession.cornerB() == null ? "—" : optionSession.cornerB().toShortString();
        graphics.text(font, "A " + cornerA + "   B " + cornerB, actionLeft, settingValueY + 24, 0xFF9EADC2);
        EditorSession session = EditorSession.getInstance();
        int selected = session.activeTool().ordinal();
        int visibleRows = Math.max(1, (contentBottom - contentTop) / (tileHeight + TILE_GAP));
        int start = scrollOffset * columns;
        int end = Math.min(TOOLS.length, start + visibleRows * columns);

        for (int i = start; i < end; i++) {
            int local = i - start;
            int x = panelLeft + 14 + (local % columns) * (tileWidth + TILE_GAP);
            int y = contentTop + (local / columns) * (tileHeight + TILE_GAP);
            boolean active = TOOLS[i] == session.activeTool();

            graphics.fill(x, y, x + tileWidth, y + tileHeight, active ? 0xFF416FA8 : 0xFF303B50);
            if (active) {
                graphics.fill(x, y, x + 3, y + tileHeight, 0xFF83B8FF);
            } else {
                graphics.fill(x, y, x + tileWidth, y + 1, 0xFF46536A);
            }
            graphics.centeredText(font, Component.literal(TOOLS[i].displayName()),
                x + tileWidth / 2, y + (tileHeight - 8) / 2, 0xFFF2F5FA);
        }

        // Contextual actions have their own scroll position, independent of the tool palette.
        int visibleActionRows = Math.max(1, (contentBottom - actionTop) / (actionHeight + TILE_GAP));
        int firstAction = actionScrollOffset * 2;
        int lastAction = Math.min(ACTION_LABELS.length, firstAction + visibleActionRows * 2);
        for (int i = firstAction; i < lastAction; i++) {
            int local = i - firstAction;
            int x = actionLeft + (local % 2) * (actionWidth + TILE_GAP);
            int y = actionTop + (local / 2) * (actionHeight + TILE_GAP);
            graphics.fill(x, y, x + actionWidth, y + actionHeight, 0xFF27364B);
            graphics.fill(x, y, x + actionWidth, y + 2, 0xFF6689B8);
            graphics.centeredText(font, Component.literal(actionLabel(i)),
                x + actionWidth / 2, y + (actionHeight - 8) / 2, 0xFFF1F5FC);
        }

        // Freehand lasso is a true screen-space overlay: draw the user's finger/mouse path
        // above the world and editor chrome while the gesture is active.
        if (lassoDragging && lassoScreenPoints.size() > 1) {
            for (int i = 1; i < lassoScreenPoints.size(); i++) {
                ScreenPoint a = lassoScreenPoints.get(i - 1);
                ScreenPoint b = lassoScreenPoints.get(i);
                drawLassoSegment(graphics, a, b, 0xFF62C5FF);
            }
            ScreenPoint last = lassoScreenPoints.get(lassoScreenPoints.size() - 1);
            graphics.fill((int) last.x() - 3, (int) last.y() - 3, (int) last.x() + 4, (int) last.y() + 4, 0xFFFFD166);
        }

        // Footer/status strip.
        graphics.fill(panelLeft, bottom - FOOTER_HEIGHT, right, bottom, 0xFF202A3B);
        graphics.text(font, "TOOL  /  " + session.activeTool().displayName().toUpperCase(),
            panelLeft + 13, bottom - 18, 0xFFD6E4F8);
        SchematicData loaded = session.loadedSchematic();
        BlockRegion currentSelection = session.selection();
        String status = currentSelection != null
            ? "SEL " + (currentSelection.maxX() - currentSelection.minX() + 1) + "x"
                + (currentSelection.maxY() - currentSelection.minY() + 1) + "x"
                + (currentSelection.maxZ() - currentSelection.minZ() + 1)
            : loaded == null ? notice : "SCHEM " + loaded.width() + "x" + loaded.height() + "x" + loaded.length();
        graphics.text(font, status, panelLeft + 160, bottom - 18, 0xFF9EADC2);
        graphics.text(font, "SCROLL  •  ESC CLOSE", right - 126, bottom - 18, 0xFF9EADC2);
    }

    private boolean hasNumericSetting(EditorTool tool) {
        return switch (tool) {
            case MOVE, ROTATE, RESIZE, STACK, MIRROR, DUPLICATE,
                 BRUSH, PAINT, SCULPT, TERRAIN -> true;
            default -> false;
        };
    }

    private String actionLabel(int index) {
        EditorTool tool = EditorSession.getInstance().activeTool();
        if (index == 1 && (tool == EditorTool.TERRAIN || tool == EditorTool.SCULPT)) return "LOWER TERRAIN";
        if (index == 1 && tool == EditorTool.LASSO) return "CANCEL LASSO";
        if (index == 2 && (tool == EditorTool.TERRAIN || tool == EditorTool.SCULPT)) return "SMOOTH TERRAIN";
        if (index == 1 && tool == EditorTool.FILL) return "ERASE SELECTION";
        if (index == 1 && tool == EditorTool.SELECT) return "CLEAR SELECTION";
        if (index == 1 && tool == EditorTool.BOX_SELECT) return "MARK CORNER B";
        if (index == 0 && tool == EditorTool.BOX_SELECT
            && EditorSession.getInstance().cornerA() != null
            && EditorSession.getInstance().cornerB() == null) return "MARK CORNER B";
        if (index == 1 && tool == EditorTool.RESIZE) return "SHRINK " + EditorSession.getInstance().transformDistance();
        if (index == 2 && tool == EditorTool.SELECT) return "SELECTION INFO";
        if (index == 3 && tool == EditorTool.SELECT) return "MEASURE";
        if (index != 0) return ACTION_LABELS[index];
        return switch (tool) {
            case BRUSH, PAINT -> "APPLY BRUSH";
            case SCULPT -> "RAISE TERRAIN";
            case TERRAIN -> "FLATTEN TERRAIN";
            case SMOOTH -> "SMOOTH AREA";
            case FILL -> "FILL " + EditorSession.getInstance().brushBlock().replace("minecraft:", "").toUpperCase();
            case REPLACE -> "REPLACE DIRT";
            case RESIZE -> "EXPAND " + EditorSession.getInstance().transformDistance();
            case MOVE -> "MOVE +Z " + EditorSession.getInstance().transformDistance();
            case ROTATE -> "ROTATE 90";
            case MIRROR -> "MIRROR X";
            case DUPLICATE -> "DUPLICATE";
            case STACK -> "STACK " + EditorSession.getInstance().stackCount() + " COPIES";
            case COPY -> "COPY SELECTION";
            case PASTE -> "PASTE AT PLAYER";
            case LASSO -> "FINISH LASSO";
            case SELECT, BOX_SELECT -> "MARK CORNER A";
            default -> ACTION_LABELS[index];
        };
    }

    private boolean executeActiveTool() {
        EditorTool tool = EditorSession.getInstance().activeTool();
        String command = switch (tool) {
            case BRUSH, PAINT -> brushCommand(EditorSession.getInstance().brushBlock());
            case SCULPT -> "axm terrain raise " + EditorSession.getInstance().terrainRadius() + " " + EditorSession.getInstance().brushBlock();
            case TERRAIN -> "axm terrain flatten " + EditorSession.getInstance().terrainRadius() + " " + EditorSession.getInstance().brushBlock();
            case SMOOTH -> "axm smooth";
            case FILL -> "axm set " + EditorSession.getInstance().brushBlock();
            case REPLACE -> "axm replace minecraft:dirt " + EditorSession.getInstance().brushBlock();
            case RESIZE -> "axm expand " + EditorSession.getInstance().transformDistance();
            case MOVE -> "axm move 0 0 " + EditorSession.getInstance().transformDistance();
            case ROTATE -> "axm rotate";
            case MIRROR -> "axm mirror x";
            case DUPLICATE -> "axm duplicate 0 0 " + EditorSession.getInstance().transformDistance();
            case STACK -> "axm stack " + EditorSession.getInstance().stackCount() + " 0 0 " + EditorSession.getInstance().transformDistance();
            case COPY -> "axm copy";
            case PASTE -> "axm paste";
            case SELECT -> selectionMarkCommand(true);
            case BOX_SELECT -> selectionMarkCommand(EditorSession.getInstance().cornerA() == null
                || EditorSession.getInstance().cornerB() != null);
            default -> null;
        };
        if (command == null) {
            notice = tool.displayName() + " is not implemented yet";
            return true;
        }
        sendServerCommand(command, actionLabel(0));
        return true;
    }

    private void drawLassoSegment(GuiGraphicsExtractor graphics, ScreenPoint a, ScreenPoint b, int color) {
        double dx = b.x() - a.x();
        double dy = b.y() - a.y();
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy))));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            int x = (int) Math.round(a.x() + dx * t);
            int y = (int) Math.round(a.y() + dy * t);
            graphics.fill(x - 1, y - 1, x + 2, y + 2, color);
        }
    }

    private Vec3 screenRay(double screenX, double screenY) {
        Minecraft client = Minecraft.getInstance();
        var camera = client.gameRenderer.mainCamera();
        var lookVector = camera.forwardVector();
        var upVector = camera.upVector();
        var leftVector = camera.leftVector();
        Vec3 forward = new Vec3(lookVector.x(), lookVector.y(), lookVector.z());
        Vec3 up = new Vec3(upVector.x(), upVector.y(), upVector.z());
        Vec3 left = new Vec3(leftVector.x(), leftVector.y(), leftVector.z());
        double nx = (screenX / Math.max(1, width)) * 2.0 - 1.0;
        double ny = 1.0 - (screenY / Math.max(1, height)) * 2.0;
        double fov = Math.toRadians(client.options.fov().get());
        double tangent = Math.tan(fov * 0.5);
        double aspect = (double) width / Math.max(1, height);
        Vec3 right = left.scale(-1.0);
        return forward.add(right.scale(nx * tangent * aspect)).add(up.scale(ny * tangent)).normalize();
    }

    private net.minecraft.world.phys.BlockHitResult screenBlockHit(double screenX, double screenY) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) return null;
        Vec3 origin = client.gameRenderer.mainCamera().position();
        Vec3 direction = screenRay(screenX, screenY);
        Vec3 end = origin.add(direction.scale(512.0));
        var hit = client.level.clip(new net.minecraft.world.level.ClipContext(origin, end,
            net.minecraft.world.level.ClipContext.Block.OUTLINE,
            net.minecraft.world.level.ClipContext.Fluid.NONE, client.player));
        return hit instanceof net.minecraft.world.phys.BlockHitResult blockHit
            && blockHit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK ? blockHit : null;
    }

    private boolean isInsideScreenLasso(double x, double y) {
        boolean inside = false;
        for (int i = 0, j = lassoScreenPoints.size() - 1; i < lassoScreenPoints.size(); j = i++) {
            ScreenPoint a = lassoScreenPoints.get(i);
            ScreenPoint b = lassoScreenPoints.get(j);
            if ((a.y() > y) != (b.y() > y)
                && x < (b.x() - a.x()) * (y - a.y()) / (b.y() - a.y()) + a.x()) {
                inside = !inside;
            }
        }
        return inside;
    }

    /** Converts a screen-space lasso into a depth-aware set of actual world blocks. */
    private SelectionMask buildScreenLassoMask() {
        if (lassoScreenPoints.size() < 3) throw new IllegalArgumentException("Draw a loop with at least 3 points");
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) {
            throw new IllegalArgumentException("Join a world before making a 3D selection");
        }
        double minX = lassoScreenPoints.stream().mapToDouble(ScreenPoint::x).min().orElse(0);
        double maxX = lassoScreenPoints.stream().mapToDouble(ScreenPoint::x).max().orElse(0);
        double minY = lassoScreenPoints.stream().mapToDouble(ScreenPoint::y).min().orElse(0);
        double maxY = lassoScreenPoints.stream().mapToDouble(ScreenPoint::y).max().orElse(0);
        double area = Math.max(1.0, (maxX - minX) * (maxY - minY));
        double step = Math.max(4.0, Math.sqrt(area / 128.0));
        java.util.LinkedHashSet<BlockPos> selected = new java.util.LinkedHashSet<>();
        Vec3 cameraOrigin = client.gameRenderer.mainCamera().position();
        int rays = 0;
        for (double y = minY + step * 0.5; y <= maxY && rays < 128; y += step) {
            for (double x = minX + step * 0.5; x <= maxX && rays < 128; x += step) {
                if (!isInsideScreenLasso(x, y)) continue;
                rays++;
                Vec3 direction = screenRay(x, y);
                Vec3 rayStart = cameraOrigin;
                for (int depth = 0; depth < 16 && selected.size() < 512; depth++) {
                    Vec3 rayEnd = cameraOrigin.add(direction.scale(96.0));
                    var hit = client.level.clip(new net.minecraft.world.level.ClipContext(
                        rayStart, rayEnd,
                        net.minecraft.world.level.ClipContext.Block.OUTLINE,
                        net.minecraft.world.level.ClipContext.Fluid.NONE,
                        client.player));
                    if (!(hit instanceof net.minecraft.world.phys.BlockHitResult blockHit)
                        || blockHit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) break;
                    BlockPos block = blockHit.getBlockPos().immutable();
                    if (!client.level.getBlockState(block).isAir()) selected.add(block);
                    rayStart = blockHit.getLocation().add(direction.scale(1.001));
                    if (rayStart.distanceTo(cameraOrigin) >= 96.0) break;
                }
                if (selected.size() >= 512) break;
            }
        }
        // Add the exact stroke samples too, preserving narrow shapes when the interior grid is sparse.
        for (ScreenPoint point : lassoScreenPoints) {
            if (selected.size() >= 512) break;
            var hit = screenBlockHit(point.x(), point.y());
            if (hit != null) selected.add(hit.getBlockPos().immutable());
        }
        // Integrate the precise screen-space gesture sampler with the existing depth-aware mask.
        // Keep the existing mask size bound for the server command transport.
        var gesture = new dev.doorsdabeater.axiomobile.client.interaction.PreciseSelectionGesture();
        var firstPoint = lassoScreenPoints.get(0);
        gesture.begin(dev.doorsdabeater.axiomobile.client.interaction.PreciseSelectionGesture.Mode.LASSO,
            firstPoint.x(), firstPoint.y());
        for (int i = 1; i < lassoScreenPoints.size(); i++) {
            var p = lassoScreenPoints.get(i);
            gesture.move(p.x(), p.y());
        }
        var precise = gesture.finish(client,
            dev.doorsdabeater.axiomobile.client.interaction.EditorInteractionController.getInstance().raycastEngine(), 0L);
        for (BlockPos pos : precise) {
            if (selected.size() >= 512) break;
            if (!client.level.getBlockState(pos).isAir()) selected.add(pos.immutable());
        }
        if (selected.isEmpty()) throw new IllegalArgumentException("The lasso did not pass over any selectable blocks");
        return SelectionMask.of(selected);
    }

    private boolean finishLasso() {
        EditorSession session = EditorSession.getInstance();
        try {
            SelectionMask mask = buildScreenLassoMask();
            List<BlockPos> blocks = new ArrayList<>(mask.blocks());
            sendServerCommand("axm mask clear", "CLEARING PREVIOUS MASK");
            for (int start = 0; start < blocks.size(); start += 8) {
                int end = Math.min(blocks.size(), start + 8);
                StringBuilder encoded = new StringBuilder();
                for (int i = start; i < end; i++) {
                    BlockPos pos = blocks.get(i);
                    if (encoded.length() > 0) encoded.append(';');
                    encoded.append(pos.getX()).append(',').append(pos.getY()).append(',').append(pos.getZ());
                }
                sendServerCommand("axm mask blocks " + encoded, "SENDING 3D SELECTION");
            }
            session.setSelectionMask(mask);
            session.clearLasso();
            notice = "3D lasso selected " + mask.size() + " blocks through depth";
            return true;
        } catch (IllegalArgumentException ex) {
            notice = "3D lasso: " + ex.getMessage();
            return true;
        }
    }

    private String selectionMarkCommand(boolean first) {
        Minecraft client = Minecraft.getInstance();
        if (!(client.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit)
            || hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
            notice = "Aim at a block before marking a selection corner";
            return null;
        }
        net.minecraft.core.BlockPos pos = hit.getBlockPos();
        EditorSession session = EditorSession.getInstance();
        if (first && session.cornerB() != null) session.clearSelection();
        session.markCorner(first, pos);
        return "axm " + (first ? "pos1 " : "pos2 ") + pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    private String brushCommand(String block) {
        net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getInstance();
        net.minecraft.core.BlockPos target = client.player != null ? client.player.blockPosition() : net.minecraft.core.BlockPos.ZERO;
        if (client.hitResult instanceof net.minecraft.world.phys.BlockHitResult blockHit
            && blockHit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            target = blockHit.getBlockPos();
        }
        EditorSession session = EditorSession.getInstance();
        if (session.cubeBrush()) {
            return "axm brushcube " + Math.min(15, session.brushRadius()) + " " + block + " "
                + target.getX() + " " + target.getY() + " " + target.getZ();
        }
        return "axm brush paint " + session.brushRadius() + " " + block + " "
            + target.getX() + " " + target.getY() + " " + target.getZ();
    }

    private void sendServerCommand(String command, String label) {
        Minecraft client = Minecraft.getInstance();
        if (client.getConnection() != null) {
            client.getConnection().sendCommand(command);
            notice = label + " request sent to server";
        } else {
            notice = "Join a world with Axiomobile server support";
        }
    }

    private void drawCommandButton(GuiGraphicsExtractor graphics, int x, int y, String label, boolean enabled) {
        graphics.fill(x, y, x + 44, y + 22, enabled ? 0xFF354B68 : 0xFF2B3445);
        graphics.centeredText(font, Component.literal(label), x + 22, y + 7,
            enabled ? 0xFFEAF2FF : 0xFF758196);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0 && event.button() != 1) return super.mouseClicked(event, doubleClick);
        double mouseX = event.x();
        double mouseY = event.y();

        // Outside the panel, left tap marks corner A and right tap marks corner B
        // using the current world crosshair target. This also works with touch emulation.
        boolean insidePanel = mouseX >= panelLeft && mouseX <= panelLeft + panelWidth
            && mouseY >= panelTop && mouseY <= panelTop + panelHeight;
        if (!insidePanel) {
            Minecraft client = Minecraft.getInstance();
            if (EditorSession.getInstance().activeTool() == EditorTool.EYEDROPPER) {
                if (client.level != null && client.hitResult instanceof net.minecraft.world.phys.BlockHitResult sample
                    && sample.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                    net.minecraft.world.level.block.Block sampled = client.level.getBlockState(sample.getBlockPos()).getBlock();
                    String blockId = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(sampled).toString();
                    EditorSession.getInstance().setBrushBlock(blockId);
                    notice = "Eyedropper: " + blockId;
                } else { notice = "Aim at a block to sample it"; }
                return true;
            }
            if (EditorSession.getInstance().activeTool() == EditorTool.LASSO) {
                net.minecraft.world.phys.BlockHitResult startHit = screenBlockHit(mouseX, mouseY);
                if (startHit == null) {
                    notice = "Start the lasso on a visible block";
                    return true;
                }
                lassoScreenPoints.clear();
                projectedLassoPoints.clear();
                lassoScreenPoints.add(new ScreenPoint(mouseX, mouseY));
                lassoPlaneY = startHit.getBlockPos().getY() + 1;
                lassoDragging = true;
                notice = "Freehand lasso · draw around the visible area, release to select";
                return true;
            }
            if (client.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
                && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                net.minecraft.core.BlockPos target = hit.getBlockPos();
                EditorSession session = EditorSession.getInstance();
                boolean first;
                if (session.activeTool() == EditorTool.BOX_SELECT) {
                    // Two ordinary taps define a box on touchscreens; no right-click is required.
                    first = session.cornerA() == null || session.cornerB() != null;
                    if (first && session.cornerB() != null) session.clearSelection();
                } else {
                    first = event.button() == 0;
                }
                String corner = first ? "pos1" : "pos2";
                session.markCorner(first, target);
                sendServerCommand("axm " + corner + " " + target.getX() + " " + target.getY() + " " + target.getZ(),
                    first ? (session.activeTool() == EditorTool.BOX_SELECT ? "CORNER A · TAP SECOND POINT" : "MARK A") : "MARK B");
                return true;
            }
            notice = "Aim at a block, then tap outside the panel";
            return true;
        }
        if (event.button() == 1) return super.mouseClicked(event, doubleClick);

        EditorSession options = EditorSession.getInstance();
        if (mouseY >= settingY && mouseY <= settingY + 19
            && mouseX >= settingBlockLeft && mouseX <= actionLeft + actionWidth * 2 + TILE_GAP
            && (options.activeTool() == EditorTool.BRUSH || options.activeTool() == EditorTool.PAINT
                || options.activeTool() == EditorTool.SCULPT || options.activeTool() == EditorTool.TERRAIN)) {
            int settingMid = actionLeft + actionWidth + TILE_GAP / 2;
            boolean brushSetting = options.activeTool() == EditorTool.BRUSH || options.activeTool() == EditorTool.PAINT;
            if (brushSetting && mouseX >= settingMid) {
                boolean cube = options.cycleBrushShape();
                if (cube && options.brushRadius() > 15) options.setBrushRadius(15);
                notice = "Brush shape: " + (cube ? "CUBE" : "SPHERE");
            } else {
                notice = "Block: " + options.cycleBrushBlock();
            }
            return true;
        }
        if (hasNumericSetting(options.activeTool())
            && mouseY >= settingValueY && mouseY <= settingValueY + 19
            && mouseX >= settingMinusLeft && mouseX <= settingPlusLeft + 21) {
            int delta = mouseX < settingPlusLeft ? -1 : 1;
            switch (options.activeTool()) {
                case STACK -> options.setStackCount(options.stackCount() + delta);
                case MOVE, DUPLICATE, MIRROR, ROTATE -> options.setTransformDistance(options.transformDistance() + delta);
                case SCULPT, TERRAIN -> options.setTerrainRadius(options.terrainRadius() + delta);
                default -> options.setBrushRadius(options.brushRadius() + delta);
            }
            notice = "Setting updated";
            return true;
        }

        int visibleActionRows = Math.max(1, (panelTop + panelHeight - FOOTER_HEIGHT - 8 - actionTop) / (actionHeight + TILE_GAP));
        if (mouseX >= actionLeft && mouseY >= actionTop
            && mouseY < actionTop + visibleActionRows * (actionHeight + TILE_GAP)) {
            int col = (int) ((mouseX - actionLeft) / (actionWidth + TILE_GAP));
            int row = (int) ((mouseY - actionTop) / (actionHeight + TILE_GAP));
            int index = (actionScrollOffset + row) * 2 + col;
            int x = actionLeft + col * (actionWidth + TILE_GAP);
            int y = actionTop + row * (actionHeight + TILE_GAP);
            if (col >= 0 && col < 2 && row >= 0 && row < visibleActionRows
                && index < ACTION_LABELS.length && mouseX >= x && mouseX <= x + actionWidth
                && mouseY >= y && mouseY <= y + actionHeight) {
                if (index == 0 && executeActiveTool()) return true;
                if (index == 1 && EditorSession.getInstance().activeTool() == EditorTool.LASSO) {
                    EditorSession.getInstance().clearLasso();
                    sendServerCommand("axm mask clear", "LASSO CANCELLED");
                    return true;
                }
                if (index == 1 && (EditorSession.getInstance().activeTool() == EditorTool.TERRAIN
                    || EditorSession.getInstance().activeTool() == EditorTool.SCULPT)) {
                    sendServerCommand("axm terrain lower " + EditorSession.getInstance().terrainRadius(), "LOWER TERRAIN");
                    return true;
                }
                if (index == 2 && (EditorSession.getInstance().activeTool() == EditorTool.TERRAIN
                    || EditorSession.getInstance().activeTool() == EditorTool.SCULPT)) {
                    sendServerCommand("axm terrain smooth " + EditorSession.getInstance().terrainRadius() + " " + EditorSession.getInstance().brushBlock(), "SMOOTH TERRAIN");
                    return true;
                }
                if (index == 1 && EditorSession.getInstance().activeTool() == EditorTool.FILL) {
                    sendServerCommand("axm set minecraft:air", "ERASE SELECTION");
                    return true;
                }
                if (index == 1 && EditorSession.getInstance().activeTool() == EditorTool.SELECT) {
                    EditorSession.getInstance().clearSelection();
                    sendServerCommand("axm selection clear", "CLEAR SELECTION");
                    return true;
                }
                if (index == 1 && EditorSession.getInstance().activeTool() == EditorTool.RESIZE) {
                    sendServerCommand("axm shrink " + EditorSession.getInstance().transformDistance(), "SHRINK SELECTION");
                    return true;
                }
                if (index == 1 && EditorSession.getInstance().activeTool() == EditorTool.BOX_SELECT) {
                    String command = selectionMarkCommand(false);
                    if (command != null) sendServerCommand(command, "MARK B");
                    return true;
                }
                if (index == 2 && EditorSession.getInstance().activeTool() == EditorTool.SELECT) {
                    sendServerCommand("axm selection info", "SELECTION INFO");
                    return true;
                }
                if (index == 3 && EditorSession.getInstance().activeTool() == EditorTool.SELECT) {
                    sendServerCommand("axm measure", "MEASURE SELECTION");
                    return true;
                }
                if (index >= 2 && index < ACTION_COMMANDS.length) {
                    sendServerCommand(ACTION_COMMANDS[index], ACTION_LABELS[index]);
                    return true;
                }
                notice = "That action is not available for " + EditorSession.getInstance().activeTool().displayName();
                return true;
            }
        }

        if (mouseY >= commandY && mouseY <= commandY + 22) {
            EditorHistory history = EditorSession.getInstance().history();
            if (mouseX >= undoLeft && mouseX <= undoLeft + 44) {
                sendServerCommand("axm undo", "UNDO");
                return true;
            }
            if (mouseX >= redoLeft && mouseX <= redoLeft + 44) {
                sendServerCommand("axm redo", "REDO");
                return true;
            }
            if (mouseX >= closeLeft && mouseX <= closeLeft + 22) {
                onClose();
                return true;
            }
        }

        int contentTop = panelTop + HEADER_HEIGHT + 12;
        int contentBottom = panelTop + panelHeight - FOOTER_HEIGHT - 8;
        int visibleRows = Math.max(1, (contentBottom - contentTop) / (tileHeight + TILE_GAP));
        int start = scrollOffset * columns;
        int end = Math.min(TOOLS.length, start + visibleRows * columns);

        for (int i = start; i < end; i++) {
            int local = i - start;
            int x = panelLeft + 14 + (local % columns) * (tileWidth + TILE_GAP);
            int y = contentTop + (local / columns) * (tileHeight + TILE_GAP);
            if (mouseX >= x && mouseX <= x + tileWidth && mouseY >= y && mouseY <= y + tileHeight) {
                EditorSession.getInstance().setActiveTool(TOOLS[i]);
                if (TOOLS[i] == EditorTool.SCHEMATICS) {
                    SchematicData loaded = EditorSession.getInstance().loadedSchematic();
                    notice = loaded == null ? "Use /axiomobile import <file path>" : "Schematic loaded";
                } else {
                    notice = "Tool selected";
                }
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (lassoDragging && event.button() == 0
            && EditorSession.getInstance().activeTool() == EditorTool.LASSO) {
            double x = event.x();
            double y = event.y();
            ScreenPoint previous = lassoScreenPoints.isEmpty() ? null : lassoScreenPoints.get(lassoScreenPoints.size() - 1);
            if (previous == null || Math.hypot(x - previous.x(), y - previous.y()) >= 2.0) {
                if (lassoScreenPoints.size() < 1024) lassoScreenPoints.add(new ScreenPoint(x, y));
            }
            notice = "Freehand lasso · " + lassoScreenPoints.size() + " screen points";
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (lassoDragging && event.button() == 0) {
            lassoDragging = false;
            try {
                boolean result = finishLasso();
                lassoScreenPoints.clear();
                projectedLassoPoints.clear();
                return result;
            } catch (IllegalArgumentException ex) {
                notice = "Lasso projection: " + ex.getMessage();
                lassoScreenPoints.clear();
                projectedLassoPoints.clear();
                return true;
            }
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (verticalAmount == 0) return true;
        int direction = (int) Math.signum(verticalAmount);
        int contentTop = panelTop + HEADER_HEIGHT + 12;
        int contentBottom = panelTop + panelHeight - FOOTER_HEIGHT - 8;
        if (mouseX >= actionLeft && mouseY >= actionTop && mouseY < contentBottom) {
            int visibleRows = Math.max(1, (contentBottom - actionTop) / (actionHeight + TILE_GAP));
            int totalRows = (ACTION_LABELS.length + 1) / 2;
            int maxOffset = Math.max(0, totalRows - visibleRows);
            actionScrollOffset = UiScale.clamp(actionScrollOffset - direction, 0, maxOffset);
        } else if (mouseX >= panelLeft && mouseX < actionLeft && mouseY >= contentTop && mouseY < contentBottom) {
            int rows = Math.max(1, (contentBottom - contentTop) / (tileHeight + TILE_GAP));
            int maxOffset = Math.max(0, (int) Math.ceil((double) TOOLS.length / columns) - rows);
            scrollOffset = UiScale.clamp(scrollOffset - direction, 0, maxOffset);
        }
        return true;
    }

    @Override
    public void onClose() {
        AxiomobileClient.markEditorClosed();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
