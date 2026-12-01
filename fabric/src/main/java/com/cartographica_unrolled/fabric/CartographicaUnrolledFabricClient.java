package com.cartographica_unrolled.fabric;

import com.cartographica_unrolled.client.event.ClientEvents;
import com.cartographica_unrolled.client.network.ClientNetworking;
import com.cartographica_unrolled.client.render.AtlasRenderPipelines;
import com.cartographica_unrolled.network.AtlasPayloads;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.packs.PackType;

import java.lang.reflect.Method;
import java.util.function.Consumer;

public final class CartographicaUnrolledFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FabricPlatform.setClientSender(ClientPlayNetworking::send);
        ClientEvents.onClientInit();

        KeyMapping.Category category = KeyMapping.Category.register(ClientEvents.CATEGORY_ID);
        KeyMappingHelper.registerKeyMapping(ClientEvents.createOpenAtlasKey(category));

        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(
                ClientEvents.RELOAD_LISTENER_ID,
                ClientEvents.createReloadListener()
        );

        registerRenderPipelines();
        registerClientReceivers();
        registerClientEvents();
    }

    private static void registerRenderPipelines() {
        try {
            Method registerPipeline = RenderPipelines.class.getDeclaredMethod("register", RenderPipeline.class);
            registerPipeline.setAccessible(true);
            Method registerOit = RenderPipelines.class.getDeclaredMethod("register", OitPipelineSet.class);
            registerOit.setAccessible(true);

            AtlasRenderPipelines.registerPipelines(
                    pipeline -> invokeStatic(registerPipeline, pipeline),
                    oitSet -> invokeStatic(registerOit, oitSet)
            );
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to access RenderPipelines registration methods", e);
        }
    }

    private static void invokeStatic(Method method, Object arg) {
        try {
            method.invoke(null, arg);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to register render pipeline", e);
        }
    }

    private static void registerClientReceivers() {
        registerS2C(AtlasPayloads.ForceCloseAtlasPayload.TYPE, ClientNetworking::onForceClose);
        registerS2C(AtlasPayloads.SyncAtlasMetaS2CPayload.TYPE, ClientNetworking::onSyncMeta);
        registerS2C(AtlasPayloads.SyncAtlasChunksS2CPayload.TYPE, ClientNetworking::onSyncChunks);
        registerS2C(AtlasPayloads.SyncSharePersonalS2CPayload.TYPE, ClientNetworking::onSyncSharePersonal);
        registerS2C(AtlasPayloads.SyncDeathPosS2CPayload.TYPE, ClientNetworking::onSyncDeathPos);
        registerS2C(AtlasPayloads.SyncOtherPlayersS2CPayload.TYPE, ClientNetworking::onSyncOtherPlayers);
        registerS2C(AtlasPayloads.SyncEntityAtlasDataS2CPayload.TYPE, ClientNetworking::onSyncEntityAtlasData);
    }

    private static <T extends CustomPacketPayload> void registerS2C(
            CustomPacketPayload.Type<T> type,
            Consumer<T> handler
    ) {
        ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
                context.client().execute(() -> handler.accept(payload))
        );
    }

    private static void registerClientEvents() {
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (client.isSameThread()) {
                ClientEvents.onClientLogin();
            } else {
                client.execute(ClientEvents::onClientLogin);
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            if (client.isSameThread()) {
                ClientEvents.onClientLogout();
            } else {
                client.execute(ClientEvents::onClientLogout);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> ClientEvents.onClientTickPost());
    }
}
