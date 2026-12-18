package dev.doorsdabeater.axiomobile.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * First responsive editor shell. Tool panels are intentionally data-driven and will be
 * expanded as the editing engine lands; all geometry is derived from the current GUI size.
 */
public final class EditorScreen extends Screen {
    private static final String[] TOOLS = {
        "Select", "Move", "Rotate", "Resize", "Copy", "Paste",
        "Terrain", "Paint", "Undo", "Redo", "Schematics", "Settings"
    };

    private int selectedTool;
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
    public void resize(net.minecraft.client.Minecraft minecraft, int width, int height) {
        super.resize(minecraft, width, height);
        recalculateLayout();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        recalculateLayout();

        int right = panelLeft + panelWidth;
        int bottom = panelTop + panelHeight;
        graphics.fill(panelLeft, panelTop, right, bottom, 0xF0181D29);
        graphics.fill(panelLeft, panelTop, right, panelTop + 30, 0xFF252E40);
        graphics.drawString(font, "AXIOMOBILE", panelLeft + 12, panelTop + 10, 0xFFFFFFFF);
        graphics.drawString(font, "26.2  |  EDITOR PREVIEW", panelLeft + 112, panelTop + 10, 0xFFB9C7DD);

        int contentTop = panelTop + 40;
        int contentBottom = bottom - 28;
        int visibleRows = Math.max(1, (contentBottom - contentTop) / (tileSize + 6));
        int start = scrollOffset * columns;
        int end = Math.min(TOOLS.length, start + visibleRows * columns);

        for (int i = start; i < end; i++) {
            int local = i - start;
            int col = local % columns;
            int row = local / columns;
            int x = panelLeft + 12 + col * (tileSize + 8);
            int y = contentTop + row * (tileSize + 6);
            boolean active = i == selectedTool;
            int color = active ? 0xFF426B9C : 0xFF303B50;
            graphics.fill(x, y, x + tileSize, y + tileSize, color);
            graphics.drawCenteredString(font, Component.literal(TOOLS[i]), x + tileSize / 2,
                y + (tileSize - 8) / 2, 0xFFFFFFFF);
        }

        graphics.drawString(font, "Tool: " + TOOLS[selectedTool], panelLeft + 12, bottom - 18, 0xFFD6E1F2);
        graphics.drawString(font, "Tap a tool  |  Scroll to see more  |  ESC to close",
            panelLeft + 112, bottom - 18, 0xFF9EADC2);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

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
                selectedTool = i;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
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
