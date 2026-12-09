package com.prodigiumui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ScreenButtonEditor {
    public static class TrackedWidget {
        public AbstractWidget widget;
        public String key, label;
        public int baseX, baseY;
    }

    public static boolean editMode = false;
    private static String currentScreenId = "";
    private static final List<TrackedWidget> ACTIVE_WIDGETS = new ArrayList<>();
    private static TrackedWidget dragging = null;
    private static double dragLastX, dragLastY;

    public static boolean isContainer(Screen s) {
        return s instanceof AbstractContainerScreen<?>;
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (screen instanceof HudEditorScreen) return;
        currentScreenId = screen.getClass().getName();
        ACTIVE_WIDGETS.clear();
        dragging = null;

        Map<String, UiConfig.WidgetOverride> overrides = UiConfig.get().screenWidgets.get(currentScreenId);
        int idx = 0;
        for (GuiEventListener child : event.getListenersList()) {
            if (child instanceof AbstractWidget w) {
                String msg = w.getMessage().getString();
                String key = w.getClass().getSimpleName() + "#" + idx + (msg.isEmpty() ? "" : ":" + msg);
                TrackedWidget tw = new TrackedWidget();
                tw.widget = w;
                tw.key = key;
                tw.label = w.getClass().getSimpleName() + (msg.isEmpty() ? "" : " (" + msg + ")");
                tw.baseX = w.getX();
                tw.baseY = w.getY();
                ACTIVE_WIDGETS.add(tw);

                if (overrides != null) {
                    UiConfig.WidgetOverride ov = overrides.get(key);
                    if (ov != null) {
                        w.setX(tw.baseX + ov.offsetX);
                        w.setY(tw.baseY + ov.offsetY);
                        if (!ov.visible) w.visible = false;
                    }
                }
                idx++;
            }
        }
    }

    @SubscribeEvent
    public static void onKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        if (!isContainer(event.getScreen())) return;
        if (ProdigiumUiMod.KEY_EDITOR.matches(event.getKeyCode(), event.getScanCode())) {
            editMode = !editMode;
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMouseDown(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!isContainer(event.getScreen())) return;
        int sw = event.getScreen().width;
        double mx = event.getMouseX(), my = event.getMouseY();

        if (mx >= sw - 30 && mx <= sw - 4 && my >= 4 && my <= 18 && event.getButton() == 0) {
            editMode = !editMode;
            event.setCanceled(true);
            return;
        }
        if (editMode && mx >= sw - 66 && mx <= sw - 32 && my >= 4 && my <= 18 && event.getButton() == 0) {
            UiConfig.get().screenWidgets.remove(currentScreenId);
            UiConfig.save();
            for (TrackedWidget tw : ACTIVE_WIDGETS) {
                tw.widget.setX(tw.baseX);
                tw.widget.setY(tw.baseY);
                tw.widget.visible = true;
            }
            event.setCanceled(true);
            return;
        }
        if (!editMode) return;

        for (TrackedWidget tw : ACTIVE_WIDGETS) {
            AbstractWidget w = tw.widget;
            if (mx >= w.getX() && mx <= w.getX() + w.getWidth() && my >= w.getY() && my <= w.getY() + w.getHeight()) {
                if (event.getButton() == 0) {
                    dragging = tw;
                    dragLastX = mx;
                    dragLastY = my;
                    event.setCanceled(true);
                    return;
                } else if (event.getButton() == 1) {
                    UiConfig.WidgetOverride ov = getOrCreateOverride(tw.key);
                    ov.visible = !ov.visible;
                    w.visible = ov.visible;
                    UiConfig.save();
                    event.setCanceled(true);
                    return;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onMouseDrag(ScreenEvent.MouseDragged.Pre event) {
        if (!editMode || dragging == null || event.getMouseButton() != 0) return;
        int dx = (int) Math.round(event.getMouseX() - dragLastX);
        int dy = (int) Math.round(event.getMouseY() - dragLastY);
        dragLastX = event.getMouseX();
        dragLastY = event.getMouseY();

        UiConfig.WidgetOverride ov = getOrCreateOverride(dragging.key);
        ov.offsetX += dx;
        ov.offsetY += dy;
        dragging.widget.setX(dragging.baseX + ov.offsetX);
        dragging.widget.setY(dragging.baseY + ov.offsetY);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onMouseUp(ScreenEvent.MouseButtonReleased.Pre event) {
        if (dragging != null) {
            dragging = null;
            UiConfig.save();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        if (!isContainer(event.getScreen())) return;
        GuiGraphics g = event.getGuiGraphics();
        Minecraft mc = Minecraft.getInstance();
        int sw = event.getScreen().width;

        int pillCol = editMode ? 0xFFA855F7 : 0xFF475569;
        g.fill(sw - 30, 4, sw - 4, 18, 0xCC11151E);
        g.fill(sw - 30, 4, sw - 4, 5, pillCol);
        g.fill(sw - 30, 17, sw - 4, 18, pillCol);
        g.drawCenteredString(mc.font, "UI", sw - 17, 7, editMode ? 0xFFF2C94C : 0xFFE2E8F0);

        if (!editMode) return;
        g.fill(sw - 66, 4, sw - 32, 18, 0xCC11151E);
        g.fill(sw - 66, 4, sw - 32, 5, 0xFFEF4444);
        g.drawCenteredString(mc.font, "Reset", sw - 49, 7, 0xFFFCA5A5);
        g.drawString(mc.font, "Drag buttons (Right-click: hide)", 6, 6, 0xFFF2C94C, true);

        for (TrackedWidget tw : ACTIVE_WIDGETS) {
            AbstractWidget w = tw.widget;
            int col = w.visible ? 0xFFA855F7 : 0xFFEF4444;
            int x = w.getX(), y = w.getY(), bw = w.getWidth(), bh = w.getHeight();
            g.fill(x, y, x + bw, y + 1, col);
            g.fill(x, y + bh - 1, x + bw, y + bh, col);
            g.fill(x, y, x + 1, y + bh, col);
            g.fill(x + bw - 1, y, x + bw, y + bh, col);
        }
    }

    private static UiConfig.WidgetOverride getOrCreateOverride(String key) {
        Map<String, UiConfig.WidgetOverride> map = UiConfig.get().screenWidgets.computeIfAbsent(currentScreenId, k -> new LinkedHashMap<>());
        return map.computeIfAbsent(key, k -> new UiConfig.WidgetOverride());
    }
}
