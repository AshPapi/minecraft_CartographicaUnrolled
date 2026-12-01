package com.cartographica_unrolled.mixin.client;

import com.cartographica_unrolled.client.state.AtlasStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow
    public @Nullable MultiPlayerGameMode gameMode;

    @Inject(method = "startAttack()Z", at = @At("HEAD"), cancellable = true)
    private void cartographica_unrolled$cancelStartAttack(CallbackInfoReturnable<Boolean> cir) {
        if (AtlasStateManager.shouldCancelInteraction()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "startUseItem()V", at = @At("HEAD"), cancellable = true)
    private void cartographica_unrolled$cancelStartUseItem(CallbackInfo ci) {
        if (AtlasStateManager.shouldCancelInteraction()) {
            ci.cancel();
        }
    }

    @Inject(method = "continueAttack(Z)V", at = @At("HEAD"), cancellable = true)
    private void cartographica_unrolled$cancelContinueAttack(boolean leftClick, CallbackInfo ci) {
        if (AtlasStateManager.shouldCancelInteraction()) {
            if (this.gameMode != null) {
                this.gameMode.stopDestroyBlock();
            }
            ci.cancel();
        }
    }

    @Inject(method = "pickBlockOrEntity()V", at = @At("HEAD"), cancellable = true)
    private void cartographica_unrolled$cancelPickBlock(CallbackInfo ci) {
        if (AtlasStateManager.shouldCancelInteraction()) {
            ci.cancel();
        }
    }
}
