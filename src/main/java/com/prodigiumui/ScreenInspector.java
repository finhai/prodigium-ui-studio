package com.prodigiumui;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ScreenInspector {
    public static class CapturedWidget {
        public String key, label;
        public int origX, origY, width, height;
    }

    public static String lastScreenName = "";
    public static List<CapturedWidget> lastWidgets = new ArrayList<>();

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (screen instanceof HudEditorScreen) return;

        String screenId = screen.getClass().getName();
        lastScreenName = screenId;
        lastWidgets = new ArrayList<>();
        Map<String, UiConfig.WidgetOverride> overrides = UiConfig.get().screenWidgets.get(screenId);

        int idx = 0;
        for (GuiEventListener child : event.getListenersList()) {
            if (child instanceof AbstractWidget w) {
                String msg = w.getMessage().getString();
                String key = w.getClass().getSimpleName() + "#" + idx + (msg.isEmpty() ? "" : ":" + msg);
                CapturedWidget cw = new CapturedWidget();
                cw.key = key;
                cw.label = w.getClass().getSimpleName() + (msg.isEmpty() ? "" : " (" + msg + ")");
                cw.origX = w.getX(); cw.origY = w.getY(); cw.width = w.getWidth(); cw.height = w.getHeight();
                lastWidgets.add(cw);

                if (overrides != null) {
                    UiConfig.WidgetOverride ov = overrides.get(key);
                    if (ov != null) {
                        w.setX(w.getX() + ov.offsetX);
                        w.setY(w.getY() + ov.offsetY);
                        if (!ov.visible) w.visible = false;
                    }
                }
                idx++;
            }
        }
    }
}
