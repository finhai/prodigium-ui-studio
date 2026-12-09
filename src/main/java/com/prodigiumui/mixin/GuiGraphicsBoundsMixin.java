package com.prodigiumui.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.prodigiumui.BoundsTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public class GuiGraphicsBoundsMixin {
    @Shadow @Final private PoseStack pose;

    @Inject(method = "fill(Lnet/minecraft/client/renderer/RenderType;IIIIII)V", at = @At("HEAD"))
    private void prodigiumui$onFill(RenderType rt, int x1, int y1, int x2, int y2, int z, int col, CallbackInfo ci) {
        if (BoundsTracker.isTracking()) {
            BoundsTracker.recordRect(this.pose.last().pose(), x1, y1, x2, y2);
        }
    }

    @Inject(method = "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFF)V", at = @At("HEAD"))
    private void prodigiumui$onBlit10(ResourceLocation loc, int x1, int x2, int y1, int y2, int blitOffset, float u0, float u1, float v0, float v1, CallbackInfo ci) {
        if (BoundsTracker.isTracking()) {
            BoundsTracker.recordRect(this.pose.last().pose(), x1, y1, x2, y2);
        }
    }

    @Inject(method = "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFFFFFF)V", at = @At("HEAD"))
    private void prodigiumui$onBlit14(ResourceLocation loc, int x1, int x2, int y1, int y2, int blitOffset, float u0, float u1, float v0, float v1, float r, float g, float b, float a, CallbackInfo ci) {
        if (BoundsTracker.isTracking()) {
            BoundsTracker.recordRect(this.pose.last().pose(), x1, y1, x2, y2);
        }
    }
}
