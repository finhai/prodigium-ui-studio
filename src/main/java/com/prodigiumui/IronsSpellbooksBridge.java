package com.prodigiumui;

import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Vector3f;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class IronsSpellbooksBridge {
    public static class SpellEntry {
        public ResourceLocation icon;
        public String name;
        public int schoolColor;
        public int level;
        public float cooldownPct;
        public String slot;
        public int globalIndex;
        public boolean selected;
        public String keyHint;
    }

    private static boolean initialized = false;
    private static boolean available = false;
    private static Method mGetPlayerMana, mGetSpellSelectionManager, mGetCooldownPercent, mGetCooldowns, mGetSpellCooldownsMap;
    private static Method mGetAllSpells, mGetGlobalSelectionIndex, mGetSpell, mGetLevel, mGetSpellDisplayName, mGetSpellIcon, mGetSchoolType, mGetTargetingColor;
    private static Field fSpellData, fSlot, fGlobalIndex;
    private static RegistryObject<Attribute> maxManaReg;
    private static List<KeyMapping> quickCastKeys;
    private static KeyMapping castActiveKey;

    @SuppressWarnings("unchecked")
    private static void init() {
        if (initialized) return;
        initialized = true;
        if (!ModList.get().isLoaded("irons_spellbooks")) return;
        try {
            Class<?> cCmd = Class.forName("io.redspace.ironsspellbooks.player.ClientMagicData");
            Class<?> cSsm = Class.forName("io.redspace.ironsspellbooks.api.magic.SpellSelectionManager");
            Class<?> cOpt = Class.forName("io.redspace.ironsspellbooks.api.magic.SpellSelectionManager$SelectionOption");
            Class<?> cData = Class.forName("io.redspace.ironsspellbooks.api.spells.SpellData");
            Class<?> cSpell = Class.forName("io.redspace.ironsspellbooks.api.spells.AbstractSpell");
            Class<?> cSchool = Class.forName("io.redspace.ironsspellbooks.api.spells.SchoolType");
            Class<?> cAttr = Class.forName("io.redspace.ironsspellbooks.api.registry.AttributeRegistry");
            Class<?> cKeys = Class.forName("io.redspace.ironsspellbooks.player.KeyMappings");
            Class<?> cPcd = Class.forName("io.redspace.ironsspellbooks.capabilities.magic.PlayerCooldowns");

            mGetPlayerMana = cCmd.getMethod("getPlayerMana");
            mGetSpellSelectionManager = cCmd.getMethod("getSpellSelectionManager");
            mGetCooldownPercent = cCmd.getMethod("getCooldownPercent", cSpell);
            mGetCooldowns = cCmd.getMethod("getCooldowns");
            mGetSpellCooldownsMap = cPcd.getMethod("getSpellCooldowns");
            mGetAllSpells = cSsm.getMethod("getAllSpells");
            mGetGlobalSelectionIndex = cSsm.getMethod("getGlobalSelectionIndex");
            fSpellData = cOpt.getField("spellData");
            fSlot = cOpt.getField("slot");
            fGlobalIndex = cOpt.getField("globalIndex");
            mGetSpell = cData.getMethod("getSpell");
            mGetLevel = cData.getMethod("getLevel");
            mGetSpellDisplayName = cSpell.getMethod("getDisplayName", Player.class);
            mGetSpellIcon = cSpell.getMethod("getSpellIconResource");
            mGetSchoolType = cSpell.getMethod("getSchoolType");
            mGetTargetingColor = cSchool.getMethod("getTargetingColor");
            maxManaReg = (RegistryObject<Attribute>) cAttr.getField("MAX_MANA").get(null);
            quickCastKeys = (List<KeyMapping>) cKeys.getField("QUICK_CAST_MAPPINGS").get(null);
            castActiveKey = (KeyMapping) cKeys.getField("SPELLBOOK_CAST_ACTIVE_KEYMAP").get(null);
            available = true;
        } catch (Throwable t) {
            t.printStackTrace();
            available = false;
        }
    }

    public static boolean isAvailable() { init(); return available; }

    public static int getMana() {
        if (!isAvailable()) return 0;
        try { return (int) mGetPlayerMana.invoke(null); } catch (Throwable t) { return 0; }
    }

    public static int getMaxMana(Player player) {
        if (!isAvailable() || player == null) return 0;
        try { return (int) Math.round(player.getAttributeValue(maxManaReg.get())); } catch (Throwable t) { return 100; }
    }

    public static String getCastKeyHint() {
        if (!isAvailable() || castActiveKey == null) return "R";
        try {
            String s = castActiveKey.getTranslatedKeyMessage().getString();
            return s.length() > 3 ? s.substring(0, 3) : s;
        } catch (Throwable t) { return "R"; }
    }

    @SuppressWarnings("unchecked")
    public static List<SpellEntry> getSpells(Player player) {
        List<SpellEntry> list = new ArrayList<>();
        if (!isAvailable() || player == null) return list;
        try {
            Object ssm = mGetSpellSelectionManager.invoke(null);
            if (ssm == null) return list;
            int selectedIdx = (int) mGetGlobalSelectionIndex.invoke(ssm);
            List<Object> opts = (List<Object>) mGetAllSpells.invoke(ssm);
            if (opts == null) return list;

            for (int i = 0; i < opts.size(); i++) {
                Object opt = opts.get(i);
                Object spellData = fSpellData.get(opt);
                if (spellData == null) continue;
                Object spell = mGetSpell.invoke(spellData);
                if (spell == null) continue;
                ResourceLocation icon = (ResourceLocation) mGetSpellIcon.invoke(spell);
                if (icon == null) continue;

                SpellEntry entry = new SpellEntry();
                entry.icon = icon;
                Component comp = (Component) mGetSpellDisplayName.invoke(spell, player);
                entry.name = comp != null ? comp.getString() : "";
                entry.level = (int) mGetLevel.invoke(spellData);
                entry.slot = String.valueOf(fSlot.get(opt));
                entry.globalIndex = (int) fGlobalIndex.get(opt);
                entry.selected = (entry.globalIndex == selectedIdx);
                entry.cooldownPct = (float) mGetCooldownPercent.invoke(null, spell);

                Object school = mGetSchoolType.invoke(spell);
                int rgb = 0xFF55AAFF;
                if (school != null) {
                    Vector3f v = (Vector3f) mGetTargetingColor.invoke(school);
                    if (v != null) {
                        int r = Math.min(255, Math.max(0, Math.round(v.x * 255f)));
                        int g = Math.min(255, Math.max(0, Math.round(v.y * 255f)));
                        int b = Math.min(255, Math.max(0, Math.round(v.z * 255f)));
                        rgb = (0xFF << 24) | (r << 16) | (g << 8) | b;
                    }
                }
                entry.schoolColor = rgb;

                String hint = String.valueOf(i + 1);
                if (quickCastKeys != null && i < quickCastKeys.size()) {
                    KeyMapping km = quickCastKeys.get(i);
                    if (km != null && !km.isUnbound()) {
                        hint = km.getTranslatedKeyMessage().getString();
                        if (hint.length() > 3) hint = hint.substring(0, 3);
                    }
                }
                entry.keyHint = hint;
                list.add(entry);
            }
        } catch (Throwable ignored) {}
        return list;
    }

    public static SpellEntry getSelectedSpell(Player player) {
        List<SpellEntry> spells = getSpells(player);
        for (SpellEntry e : spells) if (e.selected) return e;
        return spells.isEmpty() ? null : spells.get(0);
    }

    public static boolean hasAnyCooldown() {
        if (!isAvailable()) return false;
        try {
            Object pcd = mGetCooldowns.invoke(null);
            if (pcd == null) return false;
            Map<?, ?> map = (Map<?, ?>) mGetSpellCooldownsMap.invoke(pcd);
            return map != null && !map.isEmpty();
        } catch (Throwable t) { return false; }
    }
}
