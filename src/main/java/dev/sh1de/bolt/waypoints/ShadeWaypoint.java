package dev.sh1de.bolt.waypoints;

import java.util.UUID;

/** Data model for a single Shade waypoint. */
public final class ShadeWaypoint {
    public static final int[] COLOR_PRESETS = {
            0xFF53C9FF, // Sky Blue
            0xFF5CE68A, // Emerald
            0xFFFFD15C, // Gold
            0xFFFF6B6B, // Coral Red
            0xFFB87BFF, // Violet
            0xFFFF9B4A, // Sunset Orange
            0xFFFF72B6, // Rose Pink
            0xFF5CE1E6, // Aqua
            0xFFE8EDF5, // Pure White
            0xFF9EA8BC  // Slate
    };

    public String id;
    public String name;
    public String symbol;
    public int x;
    public int y;
    public int z;
    public int color;
    public String dimension;
    public boolean enabled;

    public ShadeWaypoint() {
        this.id = UUID.randomUUID().toString();
        this.name = "Waypoint";
        this.symbol = "W";
        this.color = COLOR_PRESETS[0];
        this.dimension = "minecraft:overworld";
        this.enabled = true;
    }

    public ShadeWaypoint(String name, String symbol, int x, int y, int z, int color, String dimension, boolean enabled) {
        this.id = UUID.randomUUID().toString();
        this.name = sanitizeName(name);
        this.symbol = sanitizeSymbol(symbol, this.name);
        this.x = x;
        this.y = y;
        this.z = z;
        this.color = (color & 0x00FFFFFF) | 0xFF000000;
        this.dimension = (dimension == null || dimension.isBlank()) ? "minecraft:overworld" : dimension;
        this.enabled = enabled;
    }

    public ShadeWaypoint copy() {
        ShadeWaypoint c = new ShadeWaypoint(this.name, this.symbol, this.x, this.y, this.z, this.color, this.dimension, this.enabled);
        c.id = this.id;
        return c;
    }

    public static String sanitizeName(String raw) {
        if (raw == null) return "Waypoint";
        String s = raw.trim().replaceAll("\\s+", " ");
        if (s.isEmpty()) return "Waypoint";
        return s.length() > 32 ? s.substring(0, 32) : s;
    }

    public static String sanitizeSymbol(String raw, String fallbackName) {
        String s = raw == null ? "" : raw.trim();
        if (s.isEmpty()) {
            s = (fallbackName != null && !fallbackName.isEmpty()) ? fallbackName.substring(0, 1) : "W";
        }
        if (s.length() > 2) s = s.substring(0, 2);
        return s.toUpperCase(java.util.Locale.ROOT);
    }

    public static String shortDimension(String dim) {
        if (dim == null) return "Overworld";
        return switch (dim) {
            case "minecraft:the_nether" -> "Nether";
            case "minecraft:the_end" -> "End";
            default -> "Overworld";
        };
    }
}
