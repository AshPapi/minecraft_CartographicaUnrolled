package com.cartographica_unrolled.neoforge;

import com.cartographica_unrolled.CartographicaUnrolled;
import com.cartographica_unrolled.item.RolledAtlasItem;
import com.cartographica_unrolled.network.AtlasPayloads;
import com.cartographica_unrolled.network.ModNetworking;
import com.cartographica_unrolled.registry.ModItems;
import com.cartographica_unrolled.registry.ModSounds;
import com.cartographica_unrolled.server.ServerEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.BiConsumer;

@Mod(CartographicaUnrolled.MOD_ID)
public final class CartographicaUnrolledNeoForge {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CartographicaUnrolled.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, CartographicaUnrolled.MOD_ID);

    private static final DeferredItem<RolledAtlasItem> ROLLED_ATLAS = ITEMS.registerItem(
            ModItems.ROLLED_ATLAS_ID.getPath(),
            RolledAtlasItem::new,
            props -> props.stacksTo(1)
    );

    private static final DeferredHolder<SoundEvent, SoundEvent> BRUSH_PAINT = registerSound(ModSounds.BRUSH_PAINT_ID);
    private static final DeferredHolder<SoundEvent, SoundEvent> ERASER_RUB = registerSound(ModSounds.ERASER_RUB_ID);
    private static final DeferredHolder<SoundEvent, SoundEvent> MARKER_PLACE = registerSound(ModSounds.MARKER_PLACE_ID);
    private static final DeferredHolder<SoundEvent, SoundEvent> MARKER_REMOVE = registerSound(ModSounds.MARKER_REMOVE_ID);

    public CartographicaUnrolledNeoForge(IEventBus modEventBus) {
        CartographicaUnrolled.init();
        ModItems.bindRolledAtlas(ROLLED_ATLAS);
        ModSounds.bind(BRUSH_PAINT, ERASER_RUB, MARKER_PLACE, MARKER_REMOVE);

        ITEMS.register(modEventBus);
        SOUND_EVENTS.register(modEventBus);

        modEventBus.addListener(CartographicaUnrolledNeoForge::onBuildCreativeModeTabContents);
        modEventBus.addListener(CartographicaUnrolledNeoForge::onRegisterPayloadHandlers);

        NeoForgeServerEvents.register(NeoForge.EVENT_BUS);
    }

    private static DeferredHolder<SoundEvent, SoundEvent> registerSound(Identifier id) {
        return SOUND_EVENTS.register(id.getPath(), () -> ModSounds.createSoundEvent(id));
    }

    private static void onBuildCreativeModeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.ROLLED_ATLAS.get());
        }
    }

    private static void onRegisterPayloadHandlers(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(ModNetworking.PROTOCOL_VERSION);

        registerC2S(registrar, AtlasPayloads.AddStrokePayload.TYPE, AtlasPayloads.AddStrokePayload.STREAM_CODEC, ModNetworking::handleAddStroke);
        registerC2S(
                registrar,
                AtlasPayloads.ReplaceStrokesPayload.TYPE,
                AtlasPayloads.ReplaceStrokesPayload.STREAM_CODEC,
                ModNetworking::handleReplaceStrokes
        );
        registerC2S(registrar, AtlasPayloads.UpsertMarkerPayload.TYPE, AtlasPayloads.UpsertMarkerPayload.STREAM_CODEC, ModNetworking::handleUpsertMarker);
        registerC2S(registrar, AtlasPayloads.RemoveMarkerPayload.TYPE, AtlasPayloads.RemoveMarkerPayload.STREAM_CODEC, ModNetworking::handleRemoveMarker);
        registerC2S(
                registrar,
                AtlasPayloads.ExploreChunksBatchPayload.TYPE,
                AtlasPayloads.ExploreChunksBatchPayload.STREAM_CODEC,
                ModNetworking::handleExploreChunks
        );
        registerC2S(registrar, AtlasPayloads.SetAtlasActionPayload.TYPE, AtlasPayloads.SetAtlasActionPayload.STREAM_CODEC, ServerEvents::handleSetAtlasAction);
        registerC2S(
                registrar,
                AtlasPayloads.SetSharePersonalPayload.TYPE,
                AtlasPayloads.SetSharePersonalPayload.STREAM_CODEC,
                ModNetworking::handleSetSharePersonal
        );
        registerC2S(registrar, AtlasPayloads.ClearDeathPosPayload.TYPE, AtlasPayloads.ClearDeathPosPayload.STREAM_CODEC, ModNetworking::handleClearDeathPos);

        registrar.playToClient(AtlasPayloads.ForceCloseAtlasPayload.TYPE, AtlasPayloads.ForceCloseAtlasPayload.STREAM_CODEC);
        registrar.playToClient(AtlasPayloads.SyncAtlasMetaS2CPayload.TYPE, AtlasPayloads.SyncAtlasMetaS2CPayload.STREAM_CODEC);
        registrar.playToClient(AtlasPayloads.SyncAtlasChunksS2CPayload.TYPE, AtlasPayloads.SyncAtlasChunksS2CPayload.STREAM_CODEC);
        registrar.playToClient(AtlasPayloads.SyncSharePersonalS2CPayload.TYPE, AtlasPayloads.SyncSharePersonalS2CPayload.STREAM_CODEC);
        registrar.playToClient(AtlasPayloads.SyncDeathPosS2CPayload.TYPE, AtlasPayloads.SyncDeathPosS2CPayload.STREAM_CODEC);
        registrar.playToClient(AtlasPayloads.SyncOtherPlayersS2CPayload.TYPE, AtlasPayloads.SyncOtherPlayersS2CPayload.STREAM_CODEC);
        registrar.playToClient(AtlasPayloads.SyncEntityAtlasDataS2CPayload.TYPE, AtlasPayloads.SyncEntityAtlasDataS2CPayload.STREAM_CODEC);
    }

    private static <T extends CustomPacketPayload> void registerC2S(
            PayloadRegistrar registrar,
            CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec,
            BiConsumer<T, ServerPlayer> handler
    ) {
        registrar.playToServer(type, codec, (payload, context) -> context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                handler.accept(payload, player);
            }
        }));
    }
}
