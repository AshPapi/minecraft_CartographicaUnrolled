package com.cartographica_unrolled.mixin.client;

import com.cartographica_unrolled.client.render.AtlasFirstPersonRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class FirstPersonHandsAndItemsRendererMixin {
    @Inject(
            method = "submitHandsWithItems("
                    + "FLcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/SubmitNodeCollector;"
                    + "Lnet/minecraft/client/renderer/state/level/PlayerRenderState;"
                    + "Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;"
                    + ")V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V",
                    ordinal = 1,
                    shift = At.Shift.AFTER
            ),
            cancellable = true
    )
    private void cartographica_unrolled$renderFirstPersonAtlas(
            float partialTicks,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            PlayerRenderState playerState,
            FirstPersonHandsAndItemsRenderState handsAndItemsState,
            CallbackInfo ci
    ) {
        if (playerState.avatarRenderState == null) {
            return;
        }
        int light = playerState.avatarRenderState.lightCoords;
        if (AtlasFirstPersonRenderer.renderFirstPerson(partialTicks, poseStack, submitNodeCollector, playerState, light)) {
            ci.cancel();
        }
    }
}
