package com.prodigiumui;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class OverlayInterceptor {
    private static final Set<String> DETECTED_OVERLAYS = new LinkedHashSet<>();
    private static boolean pushedThisOverlay = false;

    public static Set<String> getDetectedOverlays() {
        return Collections.unmodifiableSet(DETECTED_OVERLAYS);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPreOverlay(RenderGuiOverlayEvent.Pre event) {
        String id = event.getOverlay().id().toString();
        DETECTED_OVERLAYS.add(id);

        UiConfig.OverlayEntry entry = UiConfig.get().overlays.get(id);
        Minecraft mc = Minecraft.getInstance();
        if (entry != null && (!entry.enabled || (entry.hideInScreens && mc.screen != null && !(mc.screen instanceof HudEditorScreen)))) {
            event.setCanceled(true);
            pushedThisOverlay = false;
            return;
        }

        BoundsTracker.beginOverlay(id);
        if (entry != null && (entry.offsetX != 0 || entry.offsetY != 0 || Math.abs(entry.scale - 1.0f) > 0.001f)) {
            event.getGuiGraphics().pose().pushPose();
            event.getGuiGraphics().pose().translate(entry.offsetX, entry.offsetY, 0.0f);
            if (Math.abs(entry.scale - 1.0f) > 0.001f) {
                event.getGuiGraphics().pose().scale(entry.scale, entry.scale, 1.0f);
            }
            pushedThisOverlay = true;
        } else {
            pushedThisOverlay = false;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onPostOverlay(RenderGuiOverlayEvent.Post event) {
        String id = event.getOverlay().id().toString();
        BoundsTracker.endOverlay(id);
        if (pushedThisOverlay) {
            event.getGuiGraphics().pose().popPose();
            pushedThisOverlay = false;
        }
    }
}
