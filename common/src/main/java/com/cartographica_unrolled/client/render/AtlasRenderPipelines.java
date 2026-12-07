package com.cartographica_unrolled.client.render;

import com.cartographica_unrolled.CartographicaUnrolled;
import com.cartographica_unrolled.mixin.client.accessor.RenderPipelinesAccessor;
import com.cartographica_unrolled.mixin.client.accessor.RenderTypeInvoker;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class AtlasRenderPipelines {
    private static final RenderPipeline.Snippet ATLAS_OIT_BASE_SNIPPET = RenderPipeline.builder()
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.FOG)
            .withBindGroupLayout(BindGroupLayouts.LIGHTING)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withVertexShader("core/entity")
            .withFragmentShader("core/entity")
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withShaderDefine("NO_OVERLAY")
            .withCull(false)
            .buildSnippet();

    private static final RenderPipeline ATLAS_MAP_PIPELINE = RenderPipeline.builder(RenderPipelinesAccessor.cartographica_unrolled$getEntitySnippet())
            .withLocation(Identifier.fromNamespaceAndPath(CartographicaUnrolled.MOD_ID, "pipeline/atlas_map"))
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withShaderDefine("NO_OVERLAY")
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .withCull(false)
            .build();

    private static final OitPipelineSet OIT_ATLAS_MAP_PIPELINE = OitPipelineSet.builder(
                    "cartographica_unrolled_atlas_map",
                    RenderPipeline.builder(ATLAS_OIT_BASE_SNIPPET))
            .withAccumulateModifier(accumulate -> accumulate.withBindGroupLayout(BindGroupLayouts.SAMPLER2))
            .build();

    private static final RenderPipeline ATLAS_LIGHT_PIPELINE = RenderPipeline.builder(RenderPipelinesAccessor.cartographica_unrolled$getEntityNoLightmapSnippet())
            .withLocation(Identifier.fromNamespaceAndPath(CartographicaUnrolled.MOD_ID, "pipeline/atlas_light"))
            .withShaderDefine("EMISSIVE")
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withShaderDefine("NO_OVERLAY")
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
            .withCull(false)
            .build();

    private static final OitPipelineSet OIT_ATLAS_LIGHT_PIPELINE = OitPipelineSet.builder(
                    "cartographica_unrolled_atlas_light",
                    RenderPipeline.builder(ATLAS_OIT_BASE_SNIPPET).withShaderDefine("EMISSIVE").withShaderDefine("OIT_ADDITIVE"))
            .build();

    public static final RenderPipeline GUI_LIGHT_PIPELINE = RenderPipeline.builder(RenderPipelinesAccessor.cartographica_unrolled$getGuiTexturedSnippet())
            .withLocation(Identifier.fromNamespaceAndPath(CartographicaUnrolled.MOD_ID, "pipeline/gui_atlas_light"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .build();

    private static final Map<Identifier, RenderType> MAP_RENDER_TYPES = new ConcurrentHashMap<>();
    private static final Map<Identifier, RenderType> LIGHT_RENDER_TYPES = new ConcurrentHashMap<>();
    private static final MethodHandle VITRAIL_DRAWING_PACK = findStaticBoolean("dev.vitrail.render.PackChain", "drawingPack");
    private static final MethodHandle VITRAIL_HAND_SKIP = findVitrailHandSkip();

    private AtlasRenderPipelines() {
    }

    private static MethodHandle findStaticBoolean(String className, String methodName) {
        try {
            return MethodHandles.publicLookup().findStatic(
                    Class.forName(className),
                    methodName,
                    MethodType.methodType(boolean.class)
            );
        } catch (Throwable t) {
            return null;
        }
    }

    private static MethodHandle findVitrailHandSkip() {
        try {
            return MethodHandles.publicLookup().findStatic(
                    Class.forName("dev.vitrail.render.HandDraw"),
                    "skip",
                    MethodType.methodType(boolean.class, ItemStack.class)
            );
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean isShaderPackActive() {
        if (VITRAIL_DRAWING_PACK == null) {
            return false;
        }
        try {
            return (boolean) VITRAIL_DRAWING_PACK.invokeExact();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean shouldSkipFirstPersonPass() {
        if (VITRAIL_HAND_SKIP == null) {
            return false;
        }
        try {
            return (boolean) VITRAIL_HAND_SKIP.invokeExact(ItemStack.EMPTY);
        } catch (Throwable t) {
            return false;
        }
    }

    public static void registerPipelines(Consumer<RenderPipeline> pipelineRegistrar, Consumer<OitPipelineSet> oitRegistrar) {
        pipelineRegistrar.accept(ATLAS_MAP_PIPELINE);
        oitRegistrar.accept(OIT_ATLAS_MAP_PIPELINE);
        pipelineRegistrar.accept(ATLAS_LIGHT_PIPELINE);
        oitRegistrar.accept(OIT_ATLAS_LIGHT_PIPELINE);
        pipelineRegistrar.accept(GUI_LIGHT_PIPELINE);
    }

    public static void clearRenderTypeCache() {
        MAP_RENDER_TYPES.clear();
        LIGHT_RENDER_TYPES.clear();
    }

    public static RenderType atlasMapLayer(Identifier texture) {
        if (isShaderPackActive()) {
            return RenderTypes.entityTranslucent(texture, false);
        }
        return MAP_RENDER_TYPES.computeIfAbsent(texture, id -> RenderTypeInvoker.cartographica_unrolled$create(
                "cartographica_atlas_map",
                RenderSetup.builder(ATLAS_MAP_PIPELINE)
                        .setOitPipelines(OIT_ATLAS_MAP_PIPELINE)
                        .withTexture("Sampler0", id)
                        .useLightmap()
                        .createRenderSetup()
        ));
    }

    public static RenderType atlasLightLayer(Identifier texture) {
        if (isShaderPackActive()) {
            return RenderTypes.entityTranslucent(texture, false);
        }
        return LIGHT_RENDER_TYPES.computeIfAbsent(texture, id -> RenderTypeInvoker.cartographica_unrolled$create(
                "cartographica_atlas_light",
                RenderSetup.builder(ATLAS_LIGHT_PIPELINE)
                        .setOitPipelines(OIT_ATLAS_LIGHT_PIPELINE)
                        .withTexture("Sampler0", id)
                        .createRenderSetup()
        ));
    }
}
