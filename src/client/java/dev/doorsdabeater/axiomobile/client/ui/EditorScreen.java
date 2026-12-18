package dev.doorsdabeater.axiomobile.client.ui;

import dev.doorsdabeater.axiomobile.editor.EditorSession;
import dev.doorsdabeater.axiomobile.editor.EditorTool;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Responsive editor shell; all geometry is recalculated from Minecraft's logical GUI size. */
public final class EditorScreen extends Screen {
    private static final EditorTool[] TOOLS = EditorTool.values();

    private int scrollOffset;
    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelHeight;
    private int tileSize;
    private int columns;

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
        tileSize = UiScale.touchTarget(width, height);
        columns = Math.max(2, Math.min(4, (panelWidth - 24) / (tileSize + 8)));
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);
        recalculateLayout();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // Keep the world visible behind the compact editor panel.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        recalculateLayout();

        int bottom = panelTop + panelHeight;
        graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, bottom, 0xF0181D29);
        graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + 30, 0xFF252E40);
        graphics.text(font, "AXIOMOBILE", panelLeft + 12, panelTop + 10, 0xFFFFFFFF);
        graphics.text(font, "26.2  |  EDITOR", panelLeft + 112, panelTop + 10, 0xFFB9C7DD);

        int contentTop = panelTop + 40;
        int contentBottom = bottom - 28;
        int visibleRows = Math.max(1, (contentBottom - contentTop) / (tileSize + 6));
        int start = scrollOffset * columns;
        int end = Math.min(TOOLS.length, start + visibleRows * columns);
        EditorSession session = EditorSession.getInstance();
        int selected = session.activeTool().ordinal();

        for (int i = start; i < end; i++) {
            int local = i - start;
            int x = panelLeft + 12 + (local % columns) * (tileSize + 8);
            int y = contentTop + (local / columns) * (tileSize + 6);
            graphics.fill(x, y, x + tileSize, y + tileSize,
                i == selected ? 0xFF426B9C : 0xFF303B50);
            graphics.centeredText(font, Component.literal(TOOLS[i].displayName()),
                x + tileSize / 2, y + (tileSize - 8) / 2, 0xFFFFFFFF);
        }

        graphics.text(font, "Tool: " + session.activeTool().displayName(),
            panelLeft + 12, bottom - 18, 0xFFD6E1F2);
        graphics.text(font, "Tap a tool  |  Scroll for more  |  ESC to close",
            panelLeft + 112, bottom - 18, 0xFF9EADC2);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);
        double mouseX = event.x();
        double mouseY = event.y();

        int contentTop = panelTop + 40;
        int contentBottom = panelTop + panelHeight - 28;
        int visibleRows = Math.max(1, (contentBottom - contentTop) / (tileSize + 6));
        int start = scrollOffset * columns;
        int end = Math.min(TOOLS.length, start + visibleRows * columns);

        for (int i = start; i < end; i++) {
            int local = i - start;
            int x = panelLeft + 12 + (local % columns) * (tileSize + 8);
            int y = contentTop + (local / columns) * (tileSize + 6);
            if (mouseX >= x && mouseX <= x + tileSize && mouseY >= y && mouseY <= y + tileSize) {
                EditorSession.getInstance().setActiveTool(TOOLS[i]);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int rows = Math.max(1, (panelHeight - 68) / (tileSize + 6));
        int maxOffset = Math.max(0, (int) Math.ceil((double) TOOLS.length / columns) - rows);
        scrollOffset = UiScale.clamp(scrollOffset - (int) Math.signum(verticalAmount), 0, maxOffset);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
