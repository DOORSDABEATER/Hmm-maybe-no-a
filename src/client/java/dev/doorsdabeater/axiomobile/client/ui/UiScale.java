package dev.doorsdabeater.axiomobile.client.ui;

/**
 * Resolution-aware layout helpers. Minecraft screen dimensions are already GUI-scaled
 * coordinates, so this class works in logical pixels rather than raw display pixels.
 *
 * Narrow screens deliberately get a near-fullscreen workspace: Android launchers often
 * expose a much smaller logical viewport than the device's physical resolution suggests.
 */
public final class UiScale {
    public static final int MIN_TOUCH_TARGET = 40;
    public static final int RECOMMENDED_TOUCH_TARGET = 48;

    private UiScale() {}

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static int panelWidth(int screenWidth) {
        float fraction = screenWidth < 700 ? 0.96f : 0.84f;
        return clamp((int) (screenWidth * fraction), 220, 900);
    }

    public static int panelHeight(int screenHeight) {
        float fraction = screenHeight < 500 ? 0.94f : 0.88f;
        return clamp((int) (screenHeight * fraction), 160, 900);
    }

    public static int margin(int screenWidth, int screenHeight) {
        int shortest = Math.min(screenWidth, screenHeight);
        return clamp(shortest / 64, 4, 12);
    }

    public static int touchTarget(int screenWidth, int screenHeight) {
        int shortest = Math.min(screenWidth, screenHeight);
        return clamp(shortest / 8, MIN_TOUCH_TARGET, 56);
    }
}
