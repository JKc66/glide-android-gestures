package com.local.gesturerestorer.core;

import android.graphics.Color;

public enum GlideTheme {
    STEALTH(0, "Stealth Dark", "#E4E4E7", "#0E0E12", "#2A2A32", "#A1A1AA"),
    VIVID_BLUE(1, "Vivid Blue", "#38BDF8", "#0E2A5C", "#2563EB", "#60A5FA"),
    CRIMSON(2, "Crimson", "#FB7185", "#4C0519", "#E11D48", "#F43F5E"),
    VIOLET(3, "Violet", "#C084FC", "#2E1065", "#9333EA", "#A855F7"),
    EMERALD(4, "Emerald", "#34D399", "#064E3B", "#059669", "#10B981"),
    AMBER(5, "Amber", "#FBBF24", "#451A03", "#D97706", "#F59E0B");

    public final int id;
    public final String name;
    public final int accent;
    public final int bodyStart;
    public final int bodyEnd;
    public final int glow;

    GlideTheme(int id, String name, String accentHex, String bodyStartHex, String bodyEndHex, String glowHex) {
        this.id = id;
        this.name = name;
        this.accent = Color.parseColor(accentHex);
        this.bodyStart = Color.parseColor(bodyStartHex);
        this.bodyEnd = Color.parseColor(bodyEndHex);
        this.glow = Color.parseColor(glowHex);
    }

    public static GlideTheme fromId(int id) {
        for (GlideTheme t : values()) {
            if (t.id == id) return t;
        }
        return STEALTH;
    }
}
