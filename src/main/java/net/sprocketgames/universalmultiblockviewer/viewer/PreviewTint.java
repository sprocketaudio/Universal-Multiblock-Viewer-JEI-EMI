package net.sprocketgames.universalmultiblockviewer.viewer;

/** Colour providers may return -1 for no tint, or black when no world data is available. */
public final class PreviewTint {
    private PreviewTint() { }

    public static boolean missing(int color) {
        return color == -1 || (color & 0xFFFFFF) == 0;
    }

    public static int itemFallback(int color) {
        return missing(color) ? -1 : color & 0xFFFFFF;
    }
}
