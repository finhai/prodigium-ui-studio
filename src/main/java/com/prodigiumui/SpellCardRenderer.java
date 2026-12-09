package com.prodigiumui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class SpellCardRenderer {
    public static final int BOX_W = 132;
    public static final int BOX_H = 54;
    private static float displayedMana = -1f;

    public static void render(GuiGraphics g, int x, int y, float scale, boolean forceShow) {
        if (!IronsSpellbooksBridge.isAvailable()) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;

        List<IronsSpellbooksBridge.SpellEntry> spells = IronsSpellbooksBridge.getSpells(player);
        int mana = IronsSpellbooksBridge.getMana();
        int maxMana = Math.max(1, IronsSpellbooksBridge.getMaxMana(player));

        if (!forceShow && UiConfig.get().spellCardContextual && mana >= maxMana && !IronsSpellbooksBridge.hasAnyCooldown() && spells.isEmpty()) return;
        if (!forceShow && spells.isEmpty() && mana >= maxMana) return;

        if (displayedMana < 0) displayedMana = mana;
        displayedMana += (mana - displayedMana) * 0.25f;
        IronsSpellbooksBridge.SpellEntry selected = IronsSpellbooksBridge.getSelectedSpell(player);

        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1.0f);

        Font font = mc.font;
        g.fill(0, 0, BOX_W, BOX_H, 0xAA0C1018);

        String spellName = selected != null ? selected.name : (forceShow ? "Fireball" : "No Spell");
        int spellColor = selected != null ? selected.schoolColor : 0xFFFF9F43;
        if (font.width(spellName) > 64) spellName = font.plainSubstrByWidth(spellName, 60) + "...";
        g.drawString(font, spellName, 4, 3, spellColor, true);

        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) held = player.getOffhandItem();
        String itemName = held.isEmpty() ? "" : held.getHoverName().getString();
        if (font.width(itemName) > 58) itemName = font.plainSubstrByWidth(itemName, 54) + "...";
        if (!itemName.isEmpty()) g.drawString(font, itemName, BOX_W - font.width(itemName) - 4, 3, 0xFF9EA7B8, true);

        int barX = 4, barY = 15, barW = BOX_W - 8, barH = 10;
        g.fill(barX, barY, barX + barW, barY + barH, 0xEE161C26);
        g.fill(barX, barY, barX + barW, barY + 1, 0xFFD9AE48);
        g.fill(barX, barY + barH - 1, barX + barW, barY + barH, 0xFFD9AE48);
        g.fill(barX, barY, barX + 1, barY + barH, 0xFFD9AE48);
        g.fill(barX + barW - 1, barY, barX + barW, barY + barH, 0xFFD9AE48);

        float pct = Math.max(0f, Math.min(1f, displayedMana / (float) maxMana));
        int fillW = Math.round((barW - 2) * pct);
        if (fillW > 0) {
            g.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + barH - 1, 0xFF3FA9F5);
            g.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + 3, 0xFF7CD0FF);
        }
        g.drawCenteredString(font, mana + " / " + maxMana, barX + barW / 2, barY + 1, 0xFFFFFFFF);

        int slotY = 29;
        int maxShow = Math.min(5, Math.max(4, spells.size()));
        for (int i = 0; i < maxShow; i++) {
            int sx = 4 + i * 25;
            IronsSpellbooksBridge.SpellEntry e = i < spells.size() ? spells.get(i) : null;
            int border = (e != null && e.selected) ? 0xFFF2C94C : 0xFF4F5D75;

            g.fill(sx, slotY, sx + 22, slotY + 22, 0xDD11151E);
            g.fill(sx, slotY, sx + 22, slotY + 1, border);
            g.fill(sx, slotY + 21, sx + 22, slotY + 22, border);
            g.fill(sx, slotY, sx + 1, slotY + 22, border);
            g.fill(sx + 21, slotY, sx + 22, slotY + 22, border);

            if (e != null && e.icon != null) {
                RenderSystem.enableBlend();
                g.blit(e.icon, sx + 3, slotY + 3, 0, 0, 16, 16, 16, 16);
                if (e.cooldownPct > 0.001f) {
                    int ch = Math.round(18 * Math.min(1f, e.cooldownPct));
                    g.fill(sx + 2, slotY + 20 - ch, sx + 20, slotY + 20, 0xAA000000);
                }
                if (e.keyHint != null && !e.keyHint.isEmpty()) {
                    g.pose().pushPose();
                    g.pose().translate(sx + 15f, slotY + 15f, 0);
                    g.pose().scale(0.75f, 0.75f, 1.0f);
                    g.drawString(font, e.keyHint, 0, 0, 0xFFF4F6F9, true);
                    g.pose().popPose();
                }
            }
        }
        g.pose().popPose();
    }
}
