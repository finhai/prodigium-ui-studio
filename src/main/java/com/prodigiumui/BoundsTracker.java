package com.prodigiumui;

import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class BoundsTracker {
    public static class Box {
        public float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE;
        public float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        public boolean valid = false;

        public void expand(float x1, float y1, float x2, float y2) {
            minX = Math.min(minX, Math.min(x1, x2));
            minY = Math.min(minY, Math.min(y1, y2));
            maxX = Math.max(maxX, Math.max(x1, x2));
            maxY = Math.max(maxY, Math.max(y1, y2));
            valid = true;
        }

        public int x() { return Math.round(minX); }
        public int y() { return Math.round(minY); }
        public int w() { return Math.max(8, Math.round(maxX - minX)); }
        public int h() { return Math.max(8, Math.round(maxY - minY)); }
    }

    private static final Map<String, Box> BOUNDS = new LinkedHashMap<>();
    private static String currentId = null;
    private static Box currentBox = null;

    public static boolean isTracking() { return currentId != null && currentBox != null; }

    public static void beginOverlay(String id) {
        currentId = id;
        currentBox = new Box();
    }

    public static void endOverlay(String id) {
        if (currentId != null && currentId.equals(id) && currentBox != null && currentBox.valid) {
            BOUNDS.put(id, currentBox);
        }
        currentId = null;
        currentBox = null;
    }

    public static void setCustomBounds(String id, int x, int y, int w, int h) {
        Box b = new Box();
        b.expand(x, y, x + w, y + h);
        BOUNDS.put(id, b);
    }

    public static void recordRect(Matrix4f mat, float x1, float y1, float x2, float y2) {
        if (!isTracking() || mat == null) return;
        Vector3f p1 = mat.transformPosition(new Vector3f(x1, y1, 0f));
        Vector3f p2 = mat.transformPosition(new Vector3f(x2, y2, 0f));
        Minecraft mc = Minecraft.getInstance();
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        float rw = Math.abs(p2.x - p1.x);
        float rh = Math.abs(p2.y - p1.y);
        if (rw >= sw - 6 && rh >= sh - 6) return; // ignore full-screen vignettes
        if (rw <= 0.1f || rh <= 0.1f) return;
        currentBox.expand(p1.x, p1.y, p2.x, p2.y);
    }

    public static Map<String, Box> getAllBounds() {
        return Collections.unmodifiableMap(BOUNDS);
    }

    public static Box getBounds(String id) {
        return BOUNDS.get(id);
    }
}
