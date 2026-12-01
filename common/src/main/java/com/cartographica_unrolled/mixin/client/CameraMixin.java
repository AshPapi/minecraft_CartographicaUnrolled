package com.cartographica_unrolled.mixin.client;

import com.cartographica_unrolled.client.state.AtlasStateManager;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    @Final
    private static Vector3fc FORWARDS;

    @Shadow
    @Final
    private static Vector3fc UP;

    @Shadow
    @Final
    private static Vector3fc LEFT;

    @Shadow
    @Final
    private Quaternionf rotation;

    @Shadow
    @Final
    private Vector3f forwards;

    @Shadow
    @Final
    private Vector3f up;

    @Shadow
    @Final
    private Vector3f left;

    @Shadow
    private int matrixPropertiesDirty;

    @Inject(method = "alignWithEntity(F)V", at = @At("TAIL"))
    private void cartographica_unrolled$applyAtlasRoll(float partialTicks, CallbackInfo ci) {
        float roll = AtlasStateManager.getCameraRollOffset(partialTicks);
        if (roll != 0.0f) {
            this.rotation.rotateZ(-roll * Mth.DEG_TO_RAD);
            FORWARDS.rotate(this.rotation, this.forwards);
            UP.rotate(this.rotation, this.up);
            LEFT.rotate(this.rotation, this.left);
            this.matrixPropertiesDirty |= 3;
        }
    }

    @Inject(method = "calculateFov(F)F", at = @At("RETURN"), cancellable = true)
    private void cartographica_unrolled$applyAtlasFov(float partialTicks, CallbackInfoReturnable<Float> cir) {
        float fov = cir.getReturnValueF();
        float modified = AtlasStateManager.modifyFov(fov, partialTicks);
        if (modified != fov) {
            cir.setReturnValue(modified);
        }
    }
}
