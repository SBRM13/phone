package net.gta5phone;

public final class PhoneState {
    private static boolean open = false;
    private static float slideProgress = 0.0f;

    private static int selectedIndex = 0;
    private static PhoneApp activeApp = null;
    private static PhoneApp renderedApp = null;
    private static float appOpenProgress = 0.0f;

    private static final float[] iconScales = new float[]{1.10f, 1.0f};
    private static long lastNanos = System.nanoTime();
    private static float timeSeconds = 0.0f;

    private PhoneState() {
    }

    public static void toggle() {
        if (open) {
            close();
        } else {
            open();
        }
    }

    public static void open() {
        if (!open) {
            open = true;
            lastNanos = System.nanoTime();
            PhoneSounds.play(PhoneSounds.PHONE_OPEN, 1.0f, 0.75f);
        }
    }

    public static void close() {
        if (open) {
            open = false;
            lastNanos = System.nanoTime();
            PhoneSounds.play(PhoneSounds.PHONE_CLOSE, 1.0f, 0.70f);
        }
    }

    public static void forceClose() {
        open = false;
        slideProgress = 0.0f;
        activeApp = null;
        renderedApp = null;
        appOpenProgress = 0.0f;
    }

    public static void navigate(int delta) {
        if (!open || activeApp != null) {
            return;
        }
        PhoneApp[] apps = PhoneApp.values();
        int next = (selectedIndex + delta) % apps.length;
        if (next < 0) {
            next += apps.length;
        }
        if (next != selectedIndex) {
            selectedIndex = next;
            PhoneSounds.play(PhoneSounds.PHONE_NAV, 1.0f, 0.60f);
        }
    }

    public static void select() {
        if (!open || activeApp != null) {
            return;
        }
        PhoneApp[] apps = PhoneApp.values();
        activeApp = apps[selectedIndex];
        renderedApp = activeApp;
        PhoneSounds.play(PhoneSounds.PHONE_SELECT, 1.0f, 0.70f);
    }

    public static void back() {
        if (!open) {
            return;
        }
        if (activeApp != null) {
            activeApp = null;
            PhoneSounds.play(PhoneSounds.PHONE_BACK, 1.0f, 0.65f);
        } else {
            close();
        }
    }

    public static void update() {
        long now = System.nanoTime();
        float dt = (now - lastNanos) / 1_000_000_000.0f;
        lastNanos = now;
        if (dt < 0.0f) {
            dt = 0.0f;
        } else if (dt > 0.05f) {
            dt = 0.05f;
        }
        timeSeconds += dt;

        // Slide animation (~0.24s open, ~0.20s close)
        float slideSpeed = open ? 4.4f : 5.2f;
        slideProgress = approach(slideProgress, open ? 1.0f : 0.0f, dt * slideSpeed);

        // App open/close transition (~0.20s)
        float appTarget = (activeApp != null) ? 1.0f : 0.0f;
        appOpenProgress = approach(appOpenProgress, appTarget, dt * 5.2f);
        if (activeApp == null && appOpenProgress <= 0.001f) {
            renderedApp = null;
        }

        // Smooth scale interpolation for each app icon
        for (int i = 0; i < iconScales.length; i++) {
            float targetScale = (i == selectedIndex) ? 1.12f : 0.96f;
            iconScales[i] = lerp(iconScales[i], targetScale, Math.min(1.0f, dt * 14.0f));
        }

        // Reset app cleanly after full close
        if (!open && slideProgress <= 0.001f) {
            activeApp = null;
            renderedApp = null;
            appOpenProgress = 0.0f;
        }
    }

    public static boolean isOpen() {
        return open;
    }

    public static boolean shouldRender() {
        return open || slideProgress > 0.002f;
    }

    public static float getSlideEased() {
        return open ? easeOutBack(slideProgress) : easeInOutCubic(slideProgress);
    }

    public static float getSlideRaw() {
        return slideProgress;
    }

    public static int getSelectedIndex() {
        return selectedIndex;
    }

    public static PhoneApp getActiveApp() {
        return activeApp;
    }

    public static PhoneApp getRenderedApp() {
        return renderedApp;
    }

    public static float getAppOpenEased() {
        return easeOutCubic(appOpenProgress);
    }

    public static float getIconScale(int index) {
        if (index < 0 || index >= iconScales.length) {
            return 1.0f;
        }
        return iconScales[index];
    }

    public static float getTimeSeconds() {
        return timeSeconds;
    }

    private static float approach(float current, float target, float step) {
        if (current < target) {
            return Math.min(target, current + step);
        }
        return Math.max(target, current - step);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    public static float easeOutCubic(float t) {
        float x = clamp01(t);
        float inv = 1.0f - x;
        return 1.0f - inv * inv * inv;
    }

    public static float easeInOutCubic(float t) {
        float x = clamp01(t);
        return x < 0.5f
                ? 4.0f * x * x * x
                : 1.0f - (float) Math.pow(-2.0f * x + 2.0f, 3) / 2.0f;
    }

    public static float easeOutBack(float t) {
        float x = clamp01(t);
        float c1 = 1.15f;
        float c3 = c1 + 1.0f;
        return 1.0f + c3 * (float) Math.pow(x - 1.0f, 3) + c1 * (float) Math.pow(x - 1.0f, 2);
    }

    private static float clamp01(float v) {
        return Math.max(0.0f, Math.min(1.0f, v));
    }
}
