package com.cartographica_unrolled.mixin.client;

import com.cartographica_unrolled.client.state.AtlasStateManager;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {
    @Inject(method = "tick()V", at = @At("TAIL"))
    private void cartographica_unrolled$onTick(CallbackInfo ci) {
        AtlasStateManager.onMovementInput((ClientInput) (Object) this);
    }
}
