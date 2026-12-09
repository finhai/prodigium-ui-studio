package com.prodigiumui.mixin;

import com.prodigiumui.BoundsTracker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Font.class)
public abstract class FontBoundsMixin {
    @Shadow @Final public int lineHeight;
    @Shadow public abstract int width(String text);
    @Shadow public abstract int width(FormattedCharSequence text);

    @Inject(method = "drawInBatch(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;IIZ)I", at = @At("HEAD"))
    private void prodigiumui$onDrawStr(String text, float x, float y, int color, boolean shadow, Matrix4f mat, MultiBufferSource buf, Font.DisplayMode mode, int bg, int light, boolean bidi, CallbackInfoReturnable<Integer> cir) {
        if (BoundsTracker.isTracking() && text != null && !text.isEmpty()) {
            BoundsTracker.recordRect(mat, x, y, x + this.width(text), y + this.lineHeight);
        }
    }

    @Inject(method = "drawInBatch(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I", at = @At("HEAD"))
    private void prodigiumui$onDrawSeq(FormattedCharSequence text, float x, float y, int color, boolean shadow, Matrix4f mat, MultiBufferSource buf, Font.DisplayMode mode, int bg, int light, CallbackInfoReturnable<Integer> cir) {
        if (BoundsTracker.isTracking() && text != null) {
            BoundsTracker.recordRect(mat, x, y, x + this.width(text), y + this.lineHeight);
        }
    }
}
