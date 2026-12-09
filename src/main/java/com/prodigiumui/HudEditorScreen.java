package com.prodigiumui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class HudEditorScreen extends Screen {
    private final List<String> overlayIds = new ArrayList<>();
    private int selectedIdx = 0;
    private int panelX = -1, panelY = 6;
    private boolean collapsed = false;
    private boolean draggingPanel = false;
    private String draggingOverlay = null;
    private double dragLastX, dragLastY;

    private Button btnCollapse, btnPrev, btnNext, btnToggle, btnHideInGui, btnAnchor, btnXm, btnXp, btnYm, btnYp, btnSm, btnSp, btnReset, btnClose;

    public HudEditorScreen() { super(Component.literal("Prodigium UI Studio")); }

    @Override
    protected void init() {
        overlayIds.clear();
        overlayIds.addAll(UiConfig.get().overlays.keySet());
        for (String id : BoundsTracker.getAllBounds().keySet()) if (!overlayIds.contains(id)) overlayIds.add(id);
        for (String id : OverlayInterceptor.getDetectedOverlays()) if (!overlayIds.contains(id)) overlayIds.add(id);
        if (selectedIdx >= overlayIds.size()) selectedIdx = 0;
        if (panelX < 0) panelX = Math.max(4, (this.width - 280) / 2);

        btnCollapse = addRenderableWidget(Button.builder(Component.literal("-"), b -> { collapsed = !collapsed; layoutWidgets(); }).bounds(0, 0, 16, 16).build());
        btnPrev = addRenderableWidget(Button.builder(Component.literal("<"), b -> { if (!overlayIds.isEmpty()) selectedIdx = (selectedIdx - 1 + overlayIds.size()) % overlayIds.size(); refreshLabels(); }).bounds(0, 0, 18, 16).build());
        btnNext = addRenderableWidget(Button.builder(Component.literal(">"), b -> { if (!overlayIds.isEmpty()) selectedIdx = (selectedIdx + 1) % overlayIds.size(); refreshLabels(); }).bounds(0, 0, 18, 16).build());
        btnToggle = addRenderableWidget(Button.builder(Component.literal(""), b -> { UiConfig.OverlayEntry e = getSel(); if (e != null) { e.enabled = !e.enabled; UiConfig.save(); refreshLabels(); } }).bounds(0, 0, 74, 16).build());
        btnHideInGui = addRenderableWidget(Button.builder(Component.literal(""), b -> { UiConfig.OverlayEntry e = getSel(); if (e != null) { e.hideInScreens = !e.hideInScreens; UiConfig.save(); refreshLabels(); } }).bounds(0, 0, 76, 16).build());
        btnAnchor = addRenderableWidget(Button.builder(Component.literal(""), b -> { UiConfig.OverlayEntry e = getSel(); if (e != null) { e.anchor = e.anchor.next(); UiConfig.save(); refreshLabels(); } }).bounds(0, 0, 82, 16).build());
        btnXm = addRenderableWidget(Button.builder(Component.literal("X-"), b -> nudge(-4, 0)).bounds(0, 0, 20, 16).build());
        btnXp = addRenderableWidget(Button.builder(Component.literal("X+"), b -> nudge(4, 0)).bounds(0, 0, 20, 16).build());
        btnYm = addRenderableWidget(Button.builder(Component.literal("Y-"), b -> nudge(0, -4)).bounds(0, 0, 20, 16).build());
        btnYp = addRenderableWidget(Button.builder(Component.literal("Y+"), b -> nudge(0, 4)).bounds(0, 0, 20, 16).build());
        btnSm = addRenderableWidget(Button.builder(Component.literal("S-"), b -> scale(-0.1f)).bounds(0, 0, 22, 16).build());
        btnSp = addRenderableWidget(Button.builder(Component.literal("S+"), b -> scale(0.1f)).bounds(0, 0, 22, 16).build());
        btnReset = addRenderableWidget(Button.builder(Component.literal("Reset"), b -> {
            if (!overlayIds.isEmpty()) { UiConfig.get().overlays.remove(overlayIds.get(selectedIdx)); UiConfig.get().ensureDefaults(); UiConfig.save(); refreshLabels(); }
        }).bounds(0, 0, 44, 16).build());
        btnClose = addRenderableWidget(Button.builder(Component.literal("Done"), b -> { UiConfig.save(); onClose(); }).bounds(0, 0, 40, 16).build());
        layoutWidgets();
        refreshLabels();
    }

    private void layoutWidgets() {
        int px = Math.max(4, Math.min(this.width - 284, panelX));
        int py = Math.max(4, Math.min(this.height - (collapsed ? 22 : 64), panelY));
        panelX = px; panelY = py;
        btnCollapse.setMessage(Component.literal(collapsed ? "+" : "-"));
        btnCollapse.setX(px + 240); btnCollapse.setY(py + 3);
        btnClose.setX(px + 258); btnClose.setY(py + 3); btnClose.setWidth(20); btnClose.setMessage(Component.literal("X"));

        boolean show = !collapsed && draggingOverlay == null;
        for (Button b : new Button[]{btnPrev, btnNext, btnToggle, btnHideInGui, btnAnchor, btnXm, btnXp, btnYm, btnYp, btnSm, btnSp, btnReset}) b.visible = show;
        btnCollapse.visible = draggingOverlay == null;
        btnClose.visible = draggingOverlay == null;
        if (!show) return;

        btnPrev.setX(px + 4); btnPrev.setY(py + 21);
        btnNext.setX(px + 258); btnNext.setY(py + 21);
        btnToggle.setX(px + 4); btnToggle.setY(py + 40);
        btnHideInGui.setX(px + 80); btnHideInGui.setY(py + 40);
        btnAnchor.setX(px + 158); btnAnchor.setY(py + 40);
        btnReset.setX(px + 242); btnReset.setY(py + 40); btnReset.setWidth(34);

        btnXm.setX(px + 4); btnXm.setY(py + 59);
        btnXp.setX(px + 26); btnXp.setY(py + 59);
        btnYm.setX(px + 48); btnYm.setY(py + 59);
        btnYp.setX(px + 70); btnYp.setY(py + 59);
        btnSm.setX(px + 96); btnSm.setY(py + 59);
        btnSp.setX(px + 120); btnSp.setY(py + 59);
    }

    private void nudge(int dx, int dy) {
        UiConfig.OverlayEntry e = getSel();
        if (e != null) { e.offsetX += dx; e.offsetY += dy; clampIfCustom(overlayIds.get(selectedIdx), e); UiConfig.save(); }
    }

    private void scale(float d) {
        UiConfig.OverlayEntry e = getSel();
        if (e != null) { e.scale = Math.max(0.4f, Math.min(2.5f, Math.round((e.scale + d) * 10f) / 10f)); UiConfig.save(); }
    }

    private UiConfig.OverlayEntry getSel() { return overlayIds.isEmpty() ? null : UiConfig.get().getOrCreateOverlay(overlayIds.get(selectedIdx)); }

    private void refreshLabels() {
        UiConfig.OverlayEntry e = getSel();
        btnToggle.setMessage(Component.literal("Show: " + (e != null && e.enabled ? "ON" : "OFF")));
        btnHideInGui.setMessage(Component.literal("HideGUI: " + (e != null && e.hideInScreens ? "ON" : "OFF")));
        btnAnchor.setMessage(Component.literal(e != null ? e.anchor.name() : "-"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        for (Map.Entry<String, BoundsTracker.Box> en : BoundsTracker.getAllBounds().entrySet()) {
            BoundsTracker.Box b = en.getValue();
            boolean sel = !overlayIds.isEmpty() && overlayIds.get(selectedIdx).equals(en.getKey());
            int col = sel ? 0xFFA855F7 : 0x886366F1;
            int x = b.x(), y = b.y(), w = b.w(), h = b.h();
            g.fill(x, y, x + w, y + 1, col); g.fill(x, y + h - 1, x + w, y + h, col);
            g.fill(x, y, x + 1, y + h, col); g.fill(x + w - 1, y, x + w, y + h, col);
        }

        if (draggingOverlay == null) {
            int h = collapsed ? 22 : 79;
            g.fill(panelX, panelY, panelX + 280, panelY + h, 0xCC0D111A);
            g.fill(panelX, panelY, panelX + 280, panelY + 19, 0xEE182030);
            g.drawString(font, "UI Studio (Drag HUD or Bar)", panelX + 6, panelY + 6, 0xFFF2C94C, true);
            if (!collapsed) {
                String id = overlayIds.isEmpty() ? "None" : overlayIds.get(selectedIdx);
                if (font.width(id) > 228) id = font.plainSubstrByWidth(id, 224) + "...";
                g.drawCenteredString(font, id, panelX + 140, panelY + 25, 0xFFE2E8F0);
                UiConfig.OverlayEntry e = getSel();
                if (e != null) g.drawString(font, "X:" + e.offsetX + " Y:" + e.offsetY + " S:" + e.scale, panelX + 148, panelY + 63, 0xFF94A3B8, true);
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (super.mouseClicked(mx, my, btn)) return true;
        if (btn == 0 && mx >= panelX && mx <= panelX + 238 && my >= panelY && my <= panelY + 19) {
            draggingPanel = true; dragLastX = mx; dragLastY = my; return true;
        }
        if (btn == 0) {
            for (Map.Entry<String, BoundsTracker.Box> en : BoundsTracker.getAllBounds().entrySet()) {
                BoundsTracker.Box b = en.getValue();
                if (mx >= b.x() && mx <= b.x() + b.w() && my >= b.y() && my <= b.y() + b.h()) {
                    if (!overlayIds.contains(en.getKey())) overlayIds.add(en.getKey());
                    selectedIdx = overlayIds.indexOf(en.getKey());
                    draggingOverlay = en.getKey(); dragLastX = mx; dragLastY = my;
                    layoutWidgets(); refreshLabels(); return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (btn == 0 && draggingPanel) {
            panelX += (int) Math.round(mx - dragLastX); panelY += (int) Math.round(my - dragLastY);
            dragLastX = mx; dragLastY = my; layoutWidgets(); return true;
        }
        if (btn == 0 && draggingOverlay != null) {
            UiConfig.OverlayEntry e = UiConfig.get().getOrCreateOverlay(draggingOverlay);
            e.offsetX += (int) Math.round(mx - dragLastX);
            e.offsetY += (int) Math.round(my - dragLastY);
            clampIfCustom(draggingOverlay, e);
            dragLastX = mx; dragLastY = my; return true;
        }
        return super.mouseDragged(mx, my, btn, dx, dy);
    }

    private void clampIfCustom(String id, UiConfig.OverlayEntry e) {
        BoundsTracker.Box b = BoundsTracker.getBounds(id);
        if (b == null || !id.startsWith("prodigiumui:")) return;
        int baseX = UiConfig.resolveX(e.anchor, this.width, b.w(), 0);
        int baseY = UiConfig.resolveY(e.anchor, this.height, b.h(), 0);
        e.offsetX = Math.max(-baseX, Math.min(this.width - b.w() - baseX, e.offsetX));
        e.offsetY = Math.max(-baseY, Math.min(this.height - b.h() - baseY, e.offsetY));
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        if (draggingPanel || draggingOverlay != null) {
            draggingPanel = false; draggingOverlay = null;
            UiConfig.save(); layoutWidgets(); return true;
        }
        return super.mouseReleased(mx, my, btn);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
