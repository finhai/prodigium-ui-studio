package com.prodigiumui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandler;

import java.lang.reflect.Method;
import java.util.Optional;

public class ExtraHudRenderers {
    public static final int INFO_W = 104, INFO_H = 38;
    public static final int BP_W = 86, BP_H = 22;
    public static final int SP_W = 84, SP_H = 14;

    private static boolean sbInit = false, sbOk = false;
    private static Capability<?> sbCap;
    private static Method mGetInvHandler, mGetCuriosInv, mGetEquippedCurios;

    @SuppressWarnings("unchecked")
    private static void initBackpack() {
        if (sbInit) return;
        sbInit = true;
        if (!ModList.get().isLoaded("sophisticatedbackpacks")) return;
        try {
            Class<?> cCap = Class.forName("net.p3pp3rf1y.sophisticatedbackpacks.api.CapabilityBackpackWrapper");
            sbCap = (Capability<?>) cCap.getField("BACKPACK_WRAPPER_CAPABILITY").get(null);
            Class<?> cWrap = Class.forName("net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper");
            mGetInvHandler = cWrap.getMethod("getInventoryHandler");
            if (ModList.get().isLoaded("curios")) {
                Class<?> cApi = Class.forName("top.theillusivec4.curios.api.CuriosApi");
                mGetCuriosInv = cApi.getMethod("getCuriosInventory", LivingEntity.class);
                Class<?> cHandler = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
                mGetEquippedCurios = cHandler.getMethod("getEquippedCurios");
            }
            sbOk = true;
        } catch (Throwable ignored) { sbOk = false; }
    }

    public static void renderInfoCard(GuiGraphics g, int x, int y, float scale) {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null || mc.level == null) return;

        int py = (int) Math.floor(p.getY());
        String zone = mc.level.canSeeSky(p.blockPosition()) ? "Surface" : "Cave";
        long dayTime = mc.level.getDayTime() % 24000L;
        int hours = (int) ((dayTime / 1000L + 6) % 24);
        int mins = (int) ((dayTime % 1000L) * 60 / 1000L);
        String timeStr = String.format("%02d:%02d", hours, mins);
        double dx = p.getX() - p.xo, dz = p.getZ() - p.zo;
        double speed = Math.sqrt(dx * dx + dz * dz) * 20.0;

        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1f);
        g.fill(0, 0, INFO_W, INFO_H, 0xAA0C1018);
        g.fill(0, 0, INFO_W, 1, 0xFF475569);
        g.fill(0, INFO_H - 1, INFO_W, INFO_H, 0xFF475569);
        g.pose().scale(0.85f, 0.85f, 1f);
        Font f = mc.font;
        g.drawString(f, "Y: " + py + " (" + zone + ")", 5, 5, 0xFFF2C94C, true);
        g.drawString(f, "Time: " + timeStr, 5, 17, 0xFFE2E8F0, true);
        g.drawString(f, String.format("%.1f b/s", speed), 5, 29, 0xFF7CD0FF, true);
        g.pose().popPose();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void renderBackpackCard(GuiGraphics g, int x, int y, float scale, boolean forceShow) {
        initBackpack();
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null) return;

        ItemStack bp = ItemStack.EMPTY;
        if (sbOk) {
            try {
                if (mGetCuriosInv != null) {
                    Optional<?> curOpt = ((net.minecraftforge.common.util.LazyOptional<?>) mGetCuriosInv.invoke(null, p)).resolve();
                    if (curOpt.isPresent()) {
                        IItemHandler curios = (IItemHandler) mGetEquippedCurios.invoke(curOpt.get());
                        for (int i = 0; i < curios.getSlots(); i++) {
                            ItemStack st = curios.getStackInSlot(i);
                            if (st.getCapability((Capability) sbCap).isPresent()) { bp = st; break; }
                        }
                    }
                }
                if (bp.isEmpty()) {
                    for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                        ItemStack st = p.getInventory().getItem(i);
                        if (st.getCapability((Capability) sbCap).isPresent()) { bp = st; break; }
                    }
                }
            } catch (Throwable ignored) {}
        }

        int used = 0, total = 0;
        if (!bp.isEmpty() && sbOk) {
            try {
                Optional<?> wOpt = bp.getCapability((Capability) sbCap).resolve();
                if (wOpt.isPresent()) {
                    IItemHandler inv = (IItemHandler) mGetInvHandler.invoke(wOpt.get());
                    total = inv.getSlots();
                    for (int i = 0; i < total; i++) if (!inv.getStackInSlot(i).isEmpty()) used++;
                }
            } catch (Throwable ignored) {}
        }

        if (total == 0 && !forceShow) return;
        if (total == 0) { used = 18; total = 54; }
        int pct = Math.round((used * 100f) / Math.max(1, total));

        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1f);
        g.fill(0, 0, BP_W, BP_H, 0xBB10141D);
        g.fill(0, 0, BP_W, 1, 0xFFD9AE48);
        g.fill(0, BP_H - 1, BP_W, BP_H, 0xFFD9AE48);
        if (!bp.isEmpty()) g.renderItem(bp, 3, 3);
        g.drawString(mc.font, used + "/" + total + " " + pct + "%", 22, 5, 0xFFF8FAFC, true);
        int bw = BP_W - 26;
        g.fill(22, 15, 22 + bw, 18, 0xFF1E293B);
        g.fill(22, 15, 22 + Math.round(bw * (pct / 100f)), 18, pct > 85 ? 0xFFEF4444 : 0xFFE5C158);
        g.pose().popPose();
    }

    public static void renderSpellPowerBar(GuiGraphics g, int x, int y, float scale, boolean forceShow) {
        if (!IronsSpellbooksBridge.isAvailable()) return;
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null) return;

        int maxMana = IronsSpellbooksBridge.getMaxMana(p);
        if (!forceShow && IronsSpellbooksBridge.getSpells(p).isEmpty() && maxMana <= 100) return;

        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1f);
        g.fill(0, 0, SP_W, SP_H, 0x9910141D);
        g.fill(0, 0, SP_W, 1, 0xFF475569);
        g.drawCenteredString(mc.font, "MP Cap: " + maxMana, SP_W / 2, 3, 0xFF7CD0FF);
        g.pose().popPose();
    }
}
