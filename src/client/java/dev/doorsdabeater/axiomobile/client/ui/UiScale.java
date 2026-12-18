package dev.doorsdabeater.axiomobile.client.ui;

/**
 * Resolution-aware layout helpers. Minecraft screen dimensions are already in GUI-scaled
 * coordinates, so this class works in logical pixels rather than raw display pixels.
 */
public final class UiScale {
    public static final int MIN_TOUCH_TARGET = 28;
    public static final int RECOMMENDED_TOUCH_TARGET = 36;

    private UiScale() {}

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static int panelWidth(int screenWidth) {
        return clamp((int) (screenWidth * 0.78f), 220, 520);
    }

    public static int panelHeight(int screenHeight) {
        return clamp((int) (screenHeight * 0.78f), 160, 420);
    }

    public static int margin(int screenWidth, int screenHeight) {
        int shortest = Math.min(screenWidth, screenHeight);
        return clamp(shortest / 32, 6, 18);
    }

    public static int touchTarget(int screenWidth, int screenHeight) {
        int shortest = Math.min(screenWidth, screenHeight);
        return clamp(shortest / 9, MIN_TOUCH_TARGET, 52);
    }
}
