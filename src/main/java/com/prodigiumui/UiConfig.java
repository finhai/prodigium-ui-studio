package com.prodigiumui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public class UiConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FMLPaths.CONFIGDIR.get().resolve("prodigiumui.json");

    public enum Anchor {
        TOP_LEFT, TOP_CENTER, TOP_RIGHT,
        BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT,
        CENTER;

        public Anchor next() {
            Anchor[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }
    }

    public static class OverlayEntry {
        public boolean enabled = true;
        public boolean hideInScreens = false;
        public Anchor anchor = Anchor.TOP_LEFT;
        public int offsetX = 0;
        public int offsetY = 0;
        public float scale = 1.0f;

        public OverlayEntry() {}
        public OverlayEntry(boolean enabled, boolean hideInScreens, Anchor anchor, int offsetX, int offsetY, float scale) {
            this.enabled = enabled; this.hideInScreens = hideInScreens;
            this.anchor = anchor; this.offsetX = offsetX; this.offsetY = offsetY; this.scale = scale;
        }
    }

    public static class WidgetOverride {
        public boolean visible = true;
        public int offsetX = 0;
        public int offsetY = 0;
    }

    public boolean spellCardContextual = false;
    public Map<String, OverlayEntry> overlays = new LinkedHashMap<>();
    public Map<String, Map<String, WidgetOverride>> screenWidgets = new LinkedHashMap<>();
    private static UiConfig INSTANCE;

    public static UiConfig get() { if (INSTANCE == null) load(); return INSTANCE; }

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader r = Files.newBufferedReader(CONFIG_PATH)) {
                UiConfig loaded = GSON.fromJson(r, UiConfig.class);
                if (loaded != null) { INSTANCE = loaded; INSTANCE.ensureDefaults(); return; }
            } catch (Exception e) { e.printStackTrace(); }
        }
        INSTANCE = new UiConfig();
        INSTANCE.ensureDefaults();
        save();
    }

    public static void save() {
        if (INSTANCE == null) return;
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer w = Files.newBufferedWriter(CONFIG_PATH)) { GSON.toJson(INSTANCE, w); }
        } catch (Exception e) { e.printStackTrace(); }
    }

    public void ensureDefaults() {
        if (overlays == null) overlays = new LinkedHashMap<>();
        if (screenWidgets == null) screenWidgets = new LinkedHashMap<>();
        overlays.putIfAbsent("irons_spellbooks:mana_overlay", new OverlayEntry(false, false, Anchor.BOTTOM_LEFT, 0, 0, 1.0f));
        overlays.putIfAbsent("irons_spellbooks:spell_bar", new OverlayEntry(false, false, Anchor.BOTTOM_LEFT, 0, 0, 1.0f));
        overlays.putIfAbsent("minecraft:potion_icons", new OverlayEntry(false, false, Anchor.TOP_RIGHT, 0, 0, 1.0f));
        overlays.putIfAbsent("map_atlases:atlas", new OverlayEntry(true, true, Anchor.TOP_LEFT, 0, 0, 1.0f));
        overlays.putIfAbsent("sedparties:parties_hud", new OverlayEntry(true, true, Anchor.TOP_RIGHT, 0, 0, 1.0f));

        overlays.putIfAbsent("prodigiumui:cross_hud", new OverlayEntry(true, true, Anchor.BOTTOM_LEFT, 10, -10, 1.0f));
        overlays.putIfAbsent("prodigiumui:spell_card", new OverlayEntry(true, true, Anchor.BOTTOM_LEFT, 96, -10, 1.0f));
        overlays.putIfAbsent("prodigiumui:effect_cards", new OverlayEntry(true, true, Anchor.BOTTOM_RIGHT, -10, -34, 1.0f));
        overlays.putIfAbsent("prodigiumui:info_card", new OverlayEntry(true, true, Anchor.TOP_LEFT, 74, 4, 1.0f));
        overlays.putIfAbsent("prodigiumui:backpack_card", new OverlayEntry(true, true, Anchor.BOTTOM_RIGHT, -10, -8, 1.0f));
        overlays.putIfAbsent("prodigiumui:spell_power_bar", new OverlayEntry(true, true, Anchor.BOTTOM_CENTER, -42, -52, 1.0f));
    }

    public OverlayEntry getOrCreateOverlay(String id) {
        return overlays.computeIfAbsent(id, k -> new OverlayEntry());
    }

    public static int resolveX(Anchor anchor, int screenW, int boxW, int offsetX) {
        int base = switch (anchor) {
            case TOP_LEFT, BOTTOM_LEFT -> 0;
            case TOP_CENTER, BOTTOM_CENTER, CENTER -> (screenW - boxW) / 2;
            case TOP_RIGHT, BOTTOM_RIGHT -> screenW - boxW;
        };
        return Math.max(0, Math.min(Math.max(0, screenW - boxW), base + offsetX));
    }

    public static int resolveY(Anchor anchor, int screenH, int boxH, int offsetY) {
        int base = switch (anchor) {
            case TOP_LEFT, TOP_CENTER, TOP_RIGHT -> 0;
            case CENTER -> (screenH - boxH) / 2;
            case BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT -> screenH - boxH;
        };
        return Math.max(0, Math.min(Math.max(0, screenH - boxH), base + offsetY));
    }
}
