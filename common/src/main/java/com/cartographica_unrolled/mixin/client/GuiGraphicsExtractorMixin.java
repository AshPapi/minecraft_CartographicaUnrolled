package com.cartographica_unrolled.mixin.client;

import com.cartographica_unrolled.client.render.GuiGraphicsAccess;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayDeque;
import java.util.Deque;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin implements GuiGraphicsAccess {
    @Shadow
    @Final
    private GuiRenderState guiRenderState;

    @Shadow
    @Final
    private Matrix3x2fStack pose;

    @Shadow
    public abstract int guiWidth();

    @Shadow
    public abstract int guiHeight();

    @Unique
    private final Deque<ScreenRectangle> cartographica_unrolled$scissorMirror = new ArrayDeque<>();

    @Override
    public @Nullable ScreenRectangle cartographica_unrolled$peekScissor() {
        return this.cartographica_unrolled$scissorMirror.peekLast();
    }

    @Override
    public void cartographica_unrolled$submitGuiElement(GuiElementRenderState state) {
        this.guiRenderState.addGuiElement(state);
    }

    @Inject(method = "enableScissor(IIII)V", at = @At("TAIL"))
    private void cartographica_unrolled$onEnableScissor(int x0, int y0, int x1, int y1, CallbackInfo ci) {
        ScreenRectangle local = new ScreenRectangle(x0, y0, x1 - x0, y1 - y0).transformAxisAligned(this.pose);
        ScreenRectangle parent = this.cartographica_unrolled$scissorMirror.peekLast();
        if (parent == null) {
            parent = new ScreenRectangle(0, 0, this.guiWidth(), this.guiHeight());
        }
        ScreenRectangle clipped = local.intersection(parent);
        this.cartographica_unrolled$scissorMirror.addLast(clipped != null ? clipped : ScreenRectangle.empty());
    }

    @Inject(method = "disableScissor()V", at = @At("TAIL"))
    private void cartographica_unrolled$onDisableScissor(CallbackInfo ci) {
        if (!this.cartographica_unrolled$scissorMirror.isEmpty()) {
            this.cartographica_unrolled$scissorMirror.removeLast();
        }
    }
}
