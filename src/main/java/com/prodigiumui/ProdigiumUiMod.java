package com.prodigiumui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.lwjgl.glfw.GLFW;

@Mod("prodigiumui")
public class ProdigiumUiMod {
    public static final KeyMapping KEY_EDITOR = new KeyMapping("key.prodigiumui.editor", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F9, "key.categories.prodigiumui");
    public static final KeyMapping KEY_QUICK_POTION = new KeyMapping("key.prodigiumui.quick_potion", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.categories.prodigiumui");

    public ProdigiumUiMod() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            UiConfig.load();
            IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
            modBus.addListener(ProdigiumUiMod::onRegisterKeys);
            MinecraftForge.EVENT_BUS.register(OverlayInterceptor.class);
            MinecraftForge.EVENT_BUS.register(ScreenButtonEditor.class);
            MinecraftForge.EVENT_BUS.register(ClientEvents.class);
        });
    }

    private static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY_EDITOR);
        event.register(KEY_QUICK_POTION);
    }

    public static class ClientEvents {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            while (KEY_EDITOR.consumeClick()) {
                mc.setScreen(mc.screen instanceof HudEditorScreen ? null : new HudEditorScreen());
            }
            while (KEY_QUICK_POTION.consumeClick()) {
                CrossHudRenderer.triggerQuickUse();
            }
        }

        @SubscribeEvent
        public static void onRenderGuiPost(RenderGuiEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.hideGui || mc.player == null) return;
            boolean inEditor = mc.screen instanceof HudEditorScreen;
            boolean inOther = mc.screen != null && !inEditor;
            int sw = event.getWindow().getGuiScaledWidth();
            int sh = event.getWindow().getGuiScaledHeight();
            GuiGraphics g = event.getGuiGraphics();

            renderCustom(g, "prodigiumui:cross_hud", CrossHudRenderer.BOX_W, CrossHudRenderer.BOX_H, sw, sh, inOther,
                    (x, y, s) -> CrossHudRenderer.render(g, x, y, s));
            renderCustom(g, "prodigiumui:spell_card", SpellCardRenderer.BOX_W, SpellCardRenderer.BOX_H, sw, sh, inOther,
                    (x, y, s) -> SpellCardRenderer.render(g, x, y, s, inEditor));
            renderCustom(g, "prodigiumui:effect_cards", EffectCardsRenderer.BOX_W, EffectCardsRenderer.BOX_H, sw, sh, inOther,
                    (x, y, s) -> EffectCardsRenderer.render(g, x, y, s, inEditor));
            renderCustom(g, "prodigiumui:info_card", ExtraHudRenderers.INFO_W, ExtraHudRenderers.INFO_H, sw, sh, inOther,
                    (x, y, s) -> ExtraHudRenderers.renderInfoCard(g, x, y, s));
            renderCustom(g, "prodigiumui:backpack_card", ExtraHudRenderers.BP_W, ExtraHudRenderers.BP_H, sw, sh, inOther,
                    (x, y, s) -> ExtraHudRenderers.renderBackpackCard(g, x, y, s, inEditor));
            renderCustom(g, "prodigiumui:spell_power_bar", ExtraHudRenderers.SP_W, ExtraHudRenderers.SP_H, sw, sh, inOther,
                    (x, y, s) -> ExtraHudRenderers.renderSpellPowerBar(g, x, y, s, inEditor));
        }

        private interface Drawer { void draw(int x, int y, float scale); }

        private static void renderCustom(GuiGraphics g, String id, int bw, int bh, int sw, int sh, boolean inOther, Drawer d) {
            UiConfig.OverlayEntry e = UiConfig.get().getOrCreateOverlay(id);
            int w = Math.round(bw * e.scale), h = Math.round(bh * e.scale);
            int x = UiConfig.resolveX(e.anchor, sw, w, e.offsetX);
            int y = UiConfig.resolveY(e.anchor, sh, h, e.offsetY);
            BoundsTracker.setCustomBounds(id, x, y, w, h);
            if (!e.enabled || (e.hideInScreens && inOther)) return;
            d.draw(x, y, e.scale);
        }
    }
}
