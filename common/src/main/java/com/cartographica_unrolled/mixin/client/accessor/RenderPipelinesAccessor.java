package com.cartographica_unrolled.mixin.client.accessor;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderPipelines.class)
public interface RenderPipelinesAccessor {
    @Accessor("ENTITY_SNIPPET")
    static RenderPipeline.Snippet cartographica_unrolled$getEntitySnippet() {
        throw new AssertionError();
    }

    @Accessor("ENTITY_NO_LIGHTMAP_SNIPPET")
    static RenderPipeline.Snippet cartographica_unrolled$getEntityNoLightmapSnippet() {
        throw new AssertionError();
    }

    @Accessor("GUI_TEXTURED_SNIPPET")
    static RenderPipeline.Snippet cartographica_unrolled$getGuiTexturedSnippet() {
        throw new AssertionError();
    }
}
