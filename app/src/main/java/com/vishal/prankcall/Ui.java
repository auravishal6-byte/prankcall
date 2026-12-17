package com.vishal.prankcall;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;

/** Small shared UI helpers. */
public final class Ui {

    private static final int[][] PAIRS = {
            {0xFF6D5EF8, 0xFF9B6DFF},
            {0xFF22C55E, 0xFF14B8A6},
            {0xFFF97316, 0xFFEF4444},
            {0xFF3B82F6, 0xFF06B6D4},
            {0xFFEC4899, 0xFF8B5CF6}
    };

    private Ui() {
    }

    public static int dp(Context c, float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                c.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable avatar(Context c, String name) {
        int h = name == null ? 0 : Math.abs(name.hashCode());
        int[] p = PAIRS[h % PAIRS.length];
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{p[0], p[1]});
        g.setShape(GradientDrawable.OVAL);
        return g;
    }

    public static String initials(String name) {
        if (name == null) {
            return "?";
        }
        String[] parts = name.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length && sb.length() < 2; i++) {
            if (parts[i].length() > 0) {
                sb.append(Character.toUpperCase(parts[i].charAt(0)));
            }
        }
        return sb.length() == 0 ? "?" : sb.toString();
    }

    public static String clock(int seconds) {
        int m = seconds / 60;
        int s = seconds % 60;
        return String.format(java.util.Locale.US, "%02d:%02d", m, s);
    }
}
