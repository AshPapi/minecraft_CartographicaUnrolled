package com.cartographica_unrolled.neoforge;

import com.cartographica_unrolled.CartographicaUnrolled;
import com.cartographica_unrolled.client.event.ClientEvents;
import com.cartographica_unrolled.client.network.ClientNetworking;
import com.cartographica_unrolled.client.render.AtlasFirstPersonRenderer;
import com.cartographica_unrolled.client.render.AtlasRenderPipelines;
import com.cartographica_unrolled.network.AtlasPayloads;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.function.Consumer;

@Mod(value = CartographicaUnrolled.MOD_ID, dist = Dist.CLIENT)
public final class CartographicaUnrolledNeoForgeClient {
    public CartographicaUnrolledNeoForgeClient(IEventBus modEventBus) {
        NeoForgePlatform.setClientSender(ClientPacketDistributor::sendToServer);
        AtlasFirstPersonRenderer.armRenderHook = ClientHooks::renderSpecificFirstPersonArm;
        ClientEvents.onClientInit();

        modEventBus.addListener(RegisterKeyMappingsEvent.class, event -> {
            KeyMapping.Category category = new KeyMapping.Category(ClientEvents.CATEGORY_ID);
            event.registerCategory(category);
            event.register(ClientEvents.createOpenAtlasKey(category));
        });
        modEventBus.addListener(RegisterRenderPipelinesEvent.class, event ->
                AtlasRenderPipelines.registerPipelines(event::registerPipeline, event::registerOitPipelineSet)
        );
        modEventBus.addListener(AddClientReloadListenersEvent.class, event ->
                event.addListener(ClientEvents.RELOAD_LISTENER_ID, ClientEvents.createReloadListener())
        );
        modEventBus.addListener(RegisterClientPayloadHandlersEvent.class, CartographicaUnrolledNeoForgeClient::onRegisterClientPayloadHandlers);

        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, event -> ClientEvents.onClientLogin());
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> ClientEvents.onClientLogout());
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> ClientEvents.onClientTickPost());
    }

    private static void onRegisterClientPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        registerS2C(event, AtlasPayloads.ForceCloseAtlasPayload.TYPE, ClientNetworking::onForceClose);
        registerS2C(event, AtlasPayloads.SyncAtlasMetaS2CPayload.TYPE, ClientNetworking::onSyncMeta);
        registerS2C(event, AtlasPayloads.SyncAtlasChunksS2CPayload.TYPE, ClientNetworking::onSyncChunks);
        registerS2C(event, AtlasPayloads.SyncSharePersonalS2CPayload.TYPE, ClientNetworking::onSyncSharePersonal);
        registerS2C(event, AtlasPayloads.SyncDeathPosS2CPayload.TYPE, ClientNetworking::onSyncDeathPos);
        registerS2C(event, AtlasPayloads.SyncOtherPlayersS2CPayload.TYPE, ClientNetworking::onSyncOtherPlayers);
        registerS2C(event, AtlasPayloads.SyncEntityAtlasDataS2CPayload.TYPE, ClientNetworking::onSyncEntityAtlasData);
    }

    private static <T extends CustomPacketPayload> void registerS2C(
            RegisterClientPayloadHandlersEvent event,
            CustomPacketPayload.Type<T> type,
            Consumer<T> handler
    ) {
        event.register(type, (payload, context) -> handler.accept(payload));
    }
}
