package com.torn;

import net.minecraft.util.math.MathHelper;

public final class Theme {
    public static final String[] NAMES = {"White", "Red", "Blue", "Purple", "Green", "Orange", "Custom"};
    public static final int[] COLORS = {0xFFFFFFFF, 0xFFFF4D4D, 0xFF4D8DFF, 0xFFA66BFF, 0xFF4DDB7A, 0xFFFFA14D, 0};
    public static final Setting.Mode preset = new Setting.Mode("Accent", NAMES, 0);
    public static final Setting.Num hue = new Setting.Num("Custom Hue", 0, 360, 1, 210);

    public static int accent() {
        if (preset.index < 6) return COLORS[preset.index];
        return 0xFF000000 | MathHelper.hsvToRgb((float) (hue.value / 360.0), 0.6f, 1f);
    }
    public static int swatch(int i) {
        if (i < 6) return COLORS[i];
        return 0xFF000000 | MathHelper.hsvToRgb((float) (hue.value / 360.0), 0.6f, 1f);
    }
    private Theme() {}
}
