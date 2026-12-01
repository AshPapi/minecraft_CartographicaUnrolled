package com.cartographica_unrolled.mixin.client;

import com.cartographica_unrolled.client.render.AtlasPlayerLayer;
import com.cartographica_unrolled.client.render.AtlasRenderStateAccess;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
public abstract class AvatarRenderStateMixin implements AtlasRenderStateAccess {
    @Unique
    private AtlasPlayerLayer.@Nullable RenderData cartographica_unrolled$atlasRenderData;

    @Override
    public AtlasPlayerLayer.@Nullable RenderData cartographica_unrolled$getAtlasRenderData() {
        return this.cartographica_unrolled$atlasRenderData;
    }

    @Override
    public void cartographica_unrolled$setAtlasRenderData(AtlasPlayerLayer.@Nullable RenderData data) {
        this.cartographica_unrolled$atlasRenderData = data;
    }
}
