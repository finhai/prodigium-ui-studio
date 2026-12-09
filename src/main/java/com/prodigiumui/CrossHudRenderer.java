package com.prodigiumui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionUtils;

import java.util.List;

public class CrossHudRenderer {
    public static final int BOX_W = 78;
    public static final int BOX_H = 84;

    public static class QuickConsumable {
        public int slot = -1;
        public ItemStack stack = ItemStack.EMPTY;
        public float healHearts = 0f;
    }

    public static QuickConsumable findQuickConsumable(Player player) {
        QuickConsumable best = new QuickConsumable();
        if (player == null) return best;
        Inventory inv = player.getInventory();
        int bestScore = -1;

        for (int i = 0; i < 36; i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            int score = -1;
            float hearts = 0f;

            if (st.getItem() instanceof PotionItem) {
                score = 20;
                List<MobEffectInstance> effects = PotionUtils.getMobEffects(st);
                for (MobEffectInstance eff : effects) {
                    if (eff.getEffect() == MobEffects.HEAL) {
                        hearts += (2 << eff.getAmplifier());
                        score += 100 + (eff.getAmplifier() * 20);
                    } else if (eff.getEffect() == MobEffects.REGENERATION) {
                        int rate = Math.max(1, 50 >> eff.getAmplifier());
                        hearts += (eff.getDuration() / (float) rate) * 0.5f;
                        score += 70 + (eff.getAmplifier() * 15);
                    } else if (!eff.getEffect().isBeneficial()) {
                        score -= 200;
                    } else {
                        score += 25;
                    }
                }
            } else if (st.is(Items.ENCHANTED_GOLDEN_APPLE)) {
                score = 65; hearts = 4f;
            } else if (st.is(Items.GOLDEN_APPLE)) {
                score = 55; hearts = 2f;
            }

            if (i < 9 && score > 0) score += 5;
            if (score > bestScore && score > 0) {
                bestScore = score;
                best.slot = i;
                best.stack = st;
                best.healHearts = Math.min(8f, hearts);
            }
        }
        return best;
    }

    public static void triggerQuickUse() {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.gameMode == null || mc.screen != null) return;
        QuickConsumable qc = findQuickConsumable(player);
        if (qc.slot < 0 || qc.stack.isEmpty()) return;

        Inventory inv = player.getInventory();
        if (qc.slot < 9) {
            inv.selected = qc.slot;
            mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
        } else {
            mc.gameMode.handleInventoryMouseClick(player.inventoryMenu.containerId, qc.slot, inv.selected, ClickType.SWAP, player);
            mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
        }
    }

    public static void render(GuiGraphics g, int x, int y, float scale) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;

        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1.0f);

        Font font = mc.font;
        int cx = 39, cy = 34;
        g.fill(cx - 18, cy, cx + 18, cy + 1, 0xBBE5C158);
        g.fill(cx, cy - 18, cx + 1, cy + 18, 0xBBE5C158);
        g.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFFF2C94C);

        int upX = cx - 10, upY = cy - 30;
        drawSlotFrame(g, upX, upY, 20, 20, 0xFFD9AE48);
        IronsSpellbooksBridge.SpellEntry spell = IronsSpellbooksBridge.getSelectedSpell(player);
        if (spell != null && spell.icon != null) {
            RenderSystem.enableBlend();
            g.blit(spell.icon, upX + 2, upY + 2, 0, 0, 16, 16, 16, 16);
        }
        drawKeyBadge(g, font, IronsSpellbooksBridge.getCastKeyHint(), upX + 15, upY - 3);

        int leftX = cx - 32, leftY = cy - 10;
        drawSlotFrame(g, leftX, leftY, 20, 20, 0xFF7A8599);
        ItemStack offhand = player.getOffhandItem();
        if (!offhand.isEmpty()) {
            g.renderItem(offhand, leftX + 2, leftY + 2);
            g.renderItemDecorations(font, offhand, leftX + 2, leftY + 2);
        }

        int rightX = cx + 12, rightY = cy - 10;
        drawSlotFrame(g, rightX, rightY, 20, 20, 0xFFD9AE48);
        ItemStack mainhand = player.getMainHandItem();
        if (!mainhand.isEmpty()) {
            g.renderItem(mainhand, rightX + 2, rightY + 2);
            g.renderItemDecorations(font, mainhand, rightX + 2, rightY + 2);
        }

        int downX = cx - 10, downY = cy + 10;
        drawSlotFrame(g, downX, downY, 20, 20, 0xFF8FA2C4);
        QuickConsumable qc = findQuickConsumable(player);
        if (!qc.stack.isEmpty()) {
            g.renderItem(qc.stack, downX + 2, downY + 2);
            g.renderItemDecorations(font, qc.stack, downX + 2, downY + 2);
        }
        String qKey = ProdigiumUiMod.KEY_QUICK_POTION.getTranslatedKeyMessage().getString();
        if (qKey.length() > 3) qKey = qKey.substring(0, 3);
        drawKeyBadge(g, font, qKey, downX + 15, downY - 3);

        int heartsToDraw = Math.max(0, Math.min(5, Math.round(qc.healHearts)));
        if (heartsToDraw > 0) {
            int hx = cx - (heartsToDraw * 7 - 1) / 2;
            int hy = downY + 24;
            for (int i = 0; i < heartsToDraw; i++) drawTinyHeart(g, hx + i * 7, hy);
        }
        g.pose().popPose();
    }

    private static void drawSlotFrame(GuiGraphics g, int x, int y, int w, int h, int border) {
        g.fill(x, y, x + w, y + h, 0xD810141D);
        g.fill(x, y, x + w, y + 1, border);
        g.fill(x, y + h - 1, x + w, y + h, border);
        g.fill(x, y, x + 1, y + h, border);
        g.fill(x + w - 1, y, x + w, y + h, border);
    }

    private static void drawKeyBadge(GuiGraphics g, Font font, String key, int x, int y) {
        if (key == null || key.isEmpty()) return;
        int w = Math.max(9, font.width(key) + 4);
        g.fill(x, y, x + w, y + 9, 0xEE181D26);
        g.fill(x, y, x + w, y + 1, 0xFFD9AE48);
        g.fill(x, y + 8, x + w, y + 9, 0xFFD9AE48);
        g.fill(x, y, x + 1, y + 9, 0xFFD9AE48);
        g.fill(x + w - 1, y, x + w, y + 9, 0xFFD9AE48);
        g.pose().pushPose();
        g.pose().translate(x + 2.0f, y + 1.5f, 0);
        g.pose().scale(0.75f, 0.75f, 1.0f);
        g.drawString(font, key, 0, 0, 0xFFF5E6B3, false);
        g.pose().popPose();
    }

    private static void drawTinyHeart(GuiGraphics g, int x, int y) {
        g.fill(x + 1, y, x + 2, y + 1, 0xFFE63946);
        g.fill(x + 4, y, x + 5, y + 1, 0xFFE63946);
        g.fill(x, y + 1, x + 6, y + 3, 0xFFE63946);
        g.fill(x + 1, y + 3, x + 5, y + 4, 0xFFE63946);
        g.fill(x + 2, y + 4, x + 4, y + 5, 0xFFE63946);
    }
}
