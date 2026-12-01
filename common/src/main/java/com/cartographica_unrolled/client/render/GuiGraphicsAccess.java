package com.cartographica_unrolled.client.render;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.jspecify.annotations.Nullable;

public interface GuiGraphicsAccess {
    @Nullable ScreenRectangle cartographica_unrolled$peekScissor();

    void cartographica_unrolled$submitGuiElement(GuiElementRenderState state);
}
