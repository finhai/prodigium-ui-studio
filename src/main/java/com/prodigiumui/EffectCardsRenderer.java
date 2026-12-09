package com.prodigiumui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

import java.util.*;

public class EffectCardsRenderer {
    public static final int BOX_W = 172;
    public static final int BOX_H = 112;
    private static final int CARD_H = 20;
    private static final int CARD_GAP = 3;

    private static class CardState {
        MobEffect effect;
        MobEffectInstance lastInstance;
        int maxDuration = 1;
        float slide = 0f, animY = 0f;
        boolean animYInit = false, removing = false;
    }

    private static final Map<MobEffect, CardState> CARDS = new LinkedHashMap<>();
    private static long lastNano = System.nanoTime();

    public static void render(GuiGraphics g, int x, int y, float scale, boolean editorPreview) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;

        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNano) / 1_000_000_000f);
        lastNano = now;

        Map<MobEffect, MobEffectInstance> active = new LinkedHashMap<>();
        for (MobEffectInstance inst : player.getActiveEffects()) {
            if (inst.showIcon()) active.put(inst.getEffect(), inst);
        }

        for (Map.Entry<MobEffect, MobEffectInstance> en : active.entrySet()) {
            MobEffectInstance inst = en.getValue();
            CardState st = CARDS.computeIfAbsent(en.getKey(), k -> {
                CardState c = new CardState();
                c.effect = k;
                c.maxDuration = Math.max(1, inst.getDuration());
                return c;
            });
            st.lastInstance = inst;
            st.removing = false;
            if (inst.getDuration() > st.maxDuration) st.maxDuration = inst.getDuration();
            st.slide = Math.min(1f, st.slide + dt * 5.5f);
        }

        Iterator<Map.Entry<MobEffect, CardState>> it = CARDS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<MobEffect, CardState> en = it.next();
            if (!active.containsKey(en.getKey())) {
                CardState st = en.getValue();
                st.removing = true;
                st.slide = Math.max(0f, st.slide - dt * 5.5f);
                if (st.slide <= 0.001f) it.remove();
            }
        }

        if (CARDS.isEmpty()) {
            if (!editorPreview) return;
            g.pose().pushPose();
            g.pose().translate(x, y + BOX_H - CARD_H, 0);
            g.pose().scale(scale, scale, 1.0f);
            drawCard(g, mc, null, "II", "+40% Mine", "Haste", "02:51", 0xFFD9AE48, 0.75f, 1.0f);
            g.pose().popPose();
            return;
        }

        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1.0f);

        List<CardState> ordered = new ArrayList<>(CARDS.values());
        for (int i = 0; i < ordered.size(); i++) {
            CardState st = ordered.get(i);
            float targetY = BOX_H - ((i + 1) * (CARD_H + CARD_GAP)) + CARD_GAP;
            if (!st.animYInit) { st.animY = targetY; st.animYInit = true; }
            else st.animY += (targetY - st.animY) * Math.min(1f, dt * 14f);

            float ease = 1f - (float) Math.pow(1f - st.slide, 3);
            int slideX = Math.round((1f - ease) * (BOX_W + 24));
            MobEffectInstance inst = st.lastInstance;
            String roman = toRoman(inst.getAmplifier() + 1);
            String tag = buildStatTag(st.effect, inst.getAmplifier());
            String name = st.effect.getDisplayName().getString();
            String timer = inst.isInfiniteDuration() ? "∞" : MobEffectUtil.formatDuration(inst, 1.0f).getString();
            int color = 0xFF000000 | ensureVisibleColor(st.effect.getColor());
            float durPct = inst.isInfiniteDuration() ? 1.0f : Math.max(0f, Math.min(1f, inst.getDuration() / (float) Math.max(1, st.maxDuration)));

            float alpha = ease;
            if (!st.removing && !inst.isInfiniteDuration() && inst.getDuration() < 200) {
                alpha *= 0.65f + 0.35f * (float) Math.sin((now / 1_000_000_000.0) * 10.0);
            }
            g.pose().pushPose();
            g.pose().translate(slideX, st.animY, 0);
            drawCard(g, mc, st.effect, roman, tag, name, timer, color, durPct, alpha);
            g.pose().popPose();
        }
        g.pose().popPose();
    }

    private static void drawCard(GuiGraphics g, Minecraft mc, MobEffect effect, String roman, String tag, String name, String timer, int color, float pct, float alpha) {
        Font font = mc.font;
        int bg = (Math.round(0xCC * alpha) << 24) | 0x111622;
        int border = (Math.round(0xFF * alpha) << 24) | (color & 0x00FFFFFF);

        g.fill(0, 0, BOX_W, CARD_H, bg);
        g.fill(0, 0, BOX_W, 1, border);
        g.fill(0, CARD_H - 1, BOX_W, CARD_H, border);
        g.fill(0, 0, 2, CARD_H, border);
        g.fill(BOX_W - 1, 0, BOX_W, CARD_H, border);
        int fillW = Math.round((BOX_W - 3) * pct);
        if (fillW > 0) g.fill(2, CARD_H - 2, 2 + fillW, CARD_H - 1, border);

        if (effect != null) {
            TextureAtlasSprite sprite = mc.getMobEffectTextures().get(effect);
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1f, 1f, 1f, alpha);
            g.blit(4, 2, 0, 16, 16, sprite);
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        }

        int tx = 23;
        g.pose().pushPose();
        g.pose().translate(tx, 6f, 0);
        g.pose().scale(0.85f, 0.85f, 1f);

        int white = (Math.round(0xFF * alpha) << 24) | 0xF1F5F9;
        int muted = (Math.round(0xFF * alpha) << 24) | 0xCBD5E1;
        int accent = (Math.round(0xFF * alpha) << 24) | ensureVisibleColor(color & 0x00FFFFFF);

        g.drawString(font, roman, 0, 0, white, true);
        int xOff = font.width(roman) + 4;
        if (!tag.isEmpty()) {
            g.drawString(font, tag, xOff, 0, accent, true);
            xOff += font.width(tag) + 4;
        }
        int timerW = font.width(timer);
        int maxW = Math.round((BOX_W - tx - 4) / 0.85f);
        int maxNameW = Math.max(20, maxW - xOff - timerW - 4);
        String n = font.width(name) > maxNameW ? font.plainSubstrByWidth(name, Math.max(8, maxNameW - 6)) + ".." : name;
        g.drawString(font, n, xOff, 0, muted, true);
        g.drawString(font, timer, maxW - timerW, 0, white, true);
        g.pose().popPose();
    }

    private static int ensureVisibleColor(int rgb) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        if (max < 120) {
            int boost = 140 - max;
            r = Math.min(255, r + boost);
            g = Math.min(255, g + boost / 2);
            b = Math.min(255, b + boost / 2);
        }
        return (r << 16) | (g << 8) | b;
    }

    private static String buildStatTag(MobEffect eff, int amp) {
        if (eff == MobEffects.FIRE_RESISTANCE) return "100% Fire Imm";
        if (eff == MobEffects.WATER_BREATHING) return "Water Breath";
        if (eff == MobEffects.NIGHT_VISION) return "Night Vision";
        if (eff == MobEffects.REGENERATION) return "+HP/s";
        if (eff == MobEffects.SATURATION) return "0% Hunger";
        ResourceLocation rl = BuiltInRegistries.MOB_EFFECT.getKey(eff);
        if (rl != null) {
            String path = rl.getPath();
            if (path.contains("nourish")) return "0% Hunger";
            if (path.contains("overpower")) return "+Dmg/Crit";
            if (path.contains("oakskin")) return "+Def";
        }

        Map<Attribute, AttributeModifier> mods = eff.getAttributeModifiers();
        if (mods != null && !mods.isEmpty()) {
            for (Map.Entry<Attribute, AttributeModifier> e : mods.entrySet()) {
                double amt = e.getValue().getAmount() * (amp + 1);
                String sign = amt >= 0 ? "+" : "";
                String valStr = (e.getValue().getOperation() == AttributeModifier.Operation.ADDITION)
                        ? sign + Math.round(amt)
                        : sign + Math.round(amt * 100.0) + "%";
                String attrName = e.getKey().getDescriptionId();
                if (attrName.contains("attack_speed") || attrName.contains("mining")) return valStr + " Mine";
                if (attrName.contains("armor")) return valStr + " Def";
                if (attrName.contains("attack_damage")) return valStr + " Dmg";
                if (attrName.contains("movement_speed")) return valStr + " Spd";
                if (attrName.contains("mana_regen")) return valStr + " MP";
                if (attrName.contains("max_mana")) return valStr + " Max MP";
                return valStr;
            }
        }
        return "";
    }

    private static String toRoman(int n) {
        return switch (n) {
            case 1 -> "I"; case 2 -> "II"; case 3 -> "III"; case 4 -> "IV"; case 5 -> "V";
            default -> String.valueOf(n);
        };
    }
}
