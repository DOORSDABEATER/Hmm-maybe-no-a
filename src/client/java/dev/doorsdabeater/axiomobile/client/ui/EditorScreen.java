package dev.doorsdabeater.axiomobile.client.ui;

import dev.doorsdabeater.axiomobile.editor.EditorHistory;
import dev.doorsdabeater.axiomobile.editor.EditorSession;
import dev.doorsdabeater.axiomobile.editor.EditorTool;
import dev.doorsdabeater.axiomobile.io.SchematicData;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Responsive Axiomobile editor shell.
 *
 * The visual language is an original, compact desktop-editor-inspired layout:
 * dark layered surfaces, a blue active-tool accent, and a dedicated command bar.
 */
public final class EditorScreen extends Screen {
    private static final EditorTool[] TOOLS = java.util.Arrays.stream(EditorTool.values())
        .filter(tool -> tool != EditorTool.UNDO && tool != EditorTool.REDO)
        .toArray(EditorTool[]::new);

    private static final int HEADER_HEIGHT = 38;
    private static final int FOOTER_HEIGHT = 28;
    private static final int TILE_GAP = 7;

    private int scrollOffset;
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
    private String notice = "Ready";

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
        columns = Math.max(2, Math.min(4, available / 76));
        tileWidth = Math.max(54, (available - (columns - 1) * TILE_GAP) / columns);
        tileHeight = UiScale.clamp(UiScale.touchTarget(width, height), 34, 46);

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
        drawCommandButton(graphics, undoLeft, commandY, "UNDO", EditorSession.getInstance().history().canUndo());
        drawCommandButton(graphics, redoLeft, commandY, "REDO", EditorSession.getInstance().history().canRedo());
        graphics.fill(closeLeft, commandY, closeLeft + 22, commandY + 22, 0xFF3B465B);
        graphics.centeredText(font, Component.literal("X"), closeLeft + 11, commandY + 7, 0xFFE7EDF7);

        // Tool area.
        graphics.fill(panelLeft + 8, contentTop - 5, right - 8, contentBottom, 0x66101823);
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

        // Footer/status strip.
        graphics.fill(panelLeft, bottom - FOOTER_HEIGHT, right, bottom, 0xFF202A3B);
        graphics.text(font, "TOOL  /  " + session.activeTool().displayName().toUpperCase(),
            panelLeft + 13, bottom - 18, 0xFFD6E4F8);
        SchematicData loaded = session.loadedSchematic();
        String status = loaded == null ? notice : "SCHEM " + loaded.width() + "x" + loaded.height() + "x" + loaded.length();
        graphics.text(font, status, panelLeft + 160, bottom - 18, 0xFF9EADC2);
        graphics.text(font, "SCROLL  •  ESC CLOSE", right - 126, bottom - 18, 0xFF9EADC2);
    }

    private void drawCommandButton(GuiGraphicsExtractor graphics, int x, int y, String label, boolean enabled) {
        graphics.fill(x, y, x + 44, y + 22, enabled ? 0xFF354B68 : 0xFF2B3445);
        graphics.centeredText(font, Component.literal(label), x + 22, y + 7,
            enabled ? 0xFFEAF2FF : 0xFF758196);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);
        double mouseX = event.x();
        double mouseY = event.y();

        if (mouseY >= commandY && mouseY <= commandY + 22) {
            EditorHistory history = EditorSession.getInstance().history();
            if (mouseX >= undoLeft && mouseX <= undoLeft + 44) {
                notice = history.undo() ? "Undo applied" : "Nothing to undo";
                return true;
            }
            if (mouseX >= redoLeft && mouseX <= redoLeft + 44) {
                notice = history.redo() ? "Redo applied" : "Nothing to redo";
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
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int rows = Math.max(1, (panelHeight - HEADER_HEIGHT - FOOTER_HEIGHT - 28) / (tileHeight + TILE_GAP));
        int maxOffset = Math.max(0, (int) Math.ceil((double) TOOLS.length / columns) - rows);
        scrollOffset = UiScale.clamp(scrollOffset - (int) Math.signum(verticalAmount), 0, maxOffset);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
