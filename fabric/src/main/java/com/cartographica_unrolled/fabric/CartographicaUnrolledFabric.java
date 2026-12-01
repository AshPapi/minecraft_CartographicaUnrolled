package com.cartographica_unrolled.fabric;

import com.cartographica_unrolled.CartographicaUnrolled;
import com.cartographica_unrolled.item.RolledAtlasItem;
import com.cartographica_unrolled.network.AtlasPayloads;
import com.cartographica_unrolled.network.ModNetworking;
import com.cartographica_unrolled.registry.ModItems;
import com.cartographica_unrolled.registry.ModSounds;
import com.cartographica_unrolled.server.ServerEvents;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.CreativeModeTabs;
import org.jspecify.annotations.Nullable;

import java.util.function.BiConsumer;

public final class CartographicaUnrolledFabric implements ModInitializer {
    private static @Nullable ServerPlayer justRespawnedCrossDimPlayer;

    @Override
    public void onInitialize() {
        CartographicaUnrolled.init();

        RolledAtlasItem rolledAtlas = Registry.register(BuiltInRegistries.ITEM, ModItems.ROLLED_ATLAS_KEY, ModItems.createRolledAtlasItem());
        ModItems.bindRolledAtlas(() -> rolledAtlas);

        SoundEvent brushPaint = registerSound(ModSounds.BRUSH_PAINT_ID);
        SoundEvent eraserRub = registerSound(ModSounds.ERASER_RUB_ID);
        SoundEvent markerPlace = registerSound(ModSounds.MARKER_PLACE_ID);
        SoundEvent markerRemove = registerSound(ModSounds.MARKER_REMOVE_ID);
        ModSounds.bind(() -> brushPaint, () -> eraserRub, () -> markerPlace, () -> markerRemove);

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(output -> output.accept(ModItems.ROLLED_ATLAS.get()));

        registerNetworking();
        registerServerEvents();
    }

    private static SoundEvent registerSound(Identifier id) {
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, ModSounds.createSoundEvent(id));
    }

    private static void registerNetworking() {
        registerC2S(AtlasPayloads.AddStrokePayload.TYPE, AtlasPayloads.AddStrokePayload.STREAM_CODEC, ModNetworking::handleAddStroke);
        registerC2S(AtlasPayloads.ReplaceStrokesPayload.TYPE, AtlasPayloads.ReplaceStrokesPayload.STREAM_CODEC, ModNetworking::handleReplaceStrokes);
        registerC2S(AtlasPayloads.UpsertMarkerPayload.TYPE, AtlasPayloads.UpsertMarkerPayload.STREAM_CODEC, ModNetworking::handleUpsertMarker);
        registerC2S(AtlasPayloads.RemoveMarkerPayload.TYPE, AtlasPayloads.RemoveMarkerPayload.STREAM_CODEC, ModNetworking::handleRemoveMarker);
        registerC2S(AtlasPayloads.ExploreChunksBatchPayload.TYPE, AtlasPayloads.ExploreChunksBatchPayload.STREAM_CODEC, ModNetworking::handleExploreChunks);
        registerC2S(AtlasPayloads.SetAtlasActionPayload.TYPE, AtlasPayloads.SetAtlasActionPayload.STREAM_CODEC, ServerEvents::handleSetAtlasAction);
        registerC2S(AtlasPayloads.SetSharePersonalPayload.TYPE, AtlasPayloads.SetSharePersonalPayload.STREAM_CODEC, ModNetworking::handleSetSharePersonal);
        registerC2S(AtlasPayloads.ClearDeathPosPayload.TYPE, AtlasPayloads.ClearDeathPosPayload.STREAM_CODEC, ModNetworking::handleClearDeathPos);

        PayloadTypeRegistry.clientboundPlay().register(AtlasPayloads.ForceCloseAtlasPayload.TYPE, AtlasPayloads.ForceCloseAtlasPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AtlasPayloads.SyncAtlasMetaS2CPayload.TYPE, AtlasPayloads.SyncAtlasMetaS2CPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AtlasPayloads.SyncAtlasChunksS2CPayload.TYPE, AtlasPayloads.SyncAtlasChunksS2CPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AtlasPayloads.SyncSharePersonalS2CPayload.TYPE, AtlasPayloads.SyncSharePersonalS2CPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AtlasPayloads.SyncDeathPosS2CPayload.TYPE, AtlasPayloads.SyncDeathPosS2CPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AtlasPayloads.SyncOtherPlayersS2CPayload.TYPE, AtlasPayloads.SyncOtherPlayersS2CPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AtlasPayloads.SyncEntityAtlasDataS2CPayload.TYPE, AtlasPayloads.SyncEntityAtlasDataS2CPayload.STREAM_CODEC);
    }

    private static <T extends CustomPacketPayload> void registerC2S(
            CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec,
            BiConsumer<T, ServerPlayer> handler
    ) {
        PayloadTypeRegistry.serverboundPlay().register(type, codec);
        ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
                context.server().execute(() -> handler.accept(payload, context.player()))
        );
    }

    private static void registerServerEvents() {
        EntityTrackingEvents.START_TRACKING.register(ServerEvents::onStartTracking);
        ServerPlayerEvents.JOIN.register(ServerEvents::onPlayerLoggedIn);
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            ServerEvents.onPlayerRespawn(newPlayer);
            if (oldPlayer.level() != newPlayer.level()) {
                justRespawnedCrossDimPlayer = newPlayer;
            }
        });
        ServerPlayerEvents.LEAVE.register(ServerEvents::onPlayerLoggedOut);
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> {
            if (justRespawnedCrossDimPlayer == player) {
                justRespawnedCrossDimPlayer = null;
                return;
            }
            ServerEvents.onDimensionChange(player, origin.dimension());
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            justRespawnedCrossDimPlayer = null;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                ServerEvents.onPlayerTickPost(player);
            }
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer player) {
                ServerEvents.onPlayerIncomingDamage(player);
            }
            return true;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
                ServerEvents.onPlayerDeath(player);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            justRespawnedCrossDimPlayer = null;
            ServerEvents.onServerStopping();
        });
    }
}
