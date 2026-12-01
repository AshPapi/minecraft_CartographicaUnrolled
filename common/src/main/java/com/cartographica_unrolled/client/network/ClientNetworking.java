package com.cartographica_unrolled.client.network;

import com.cartographica_unrolled.client.map.AtlasRegionCache;
import com.cartographica_unrolled.client.state.AtlasLiveTracker;
import com.cartographica_unrolled.client.state.AtlasStateManager;
import com.cartographica_unrolled.client.ui.AtlasEditorState;
import com.cartographica_unrolled.data.AtlasDataHolder;
import com.cartographica_unrolled.data.AtlasSavedData;
import com.cartographica_unrolled.data.MapMarker;
import com.cartographica_unrolled.data.MapStroke;
import com.cartographica_unrolled.network.AtlasPayloads;
import com.cartographica_unrolled.platform.AtlasPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;

import java.util.List;
import java.util.UUID;

public final class ClientNetworking {
    private ClientNetworking() {
    }

    public static String currentDimensionKey() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            return mc.level.dimension().identifier().toString();
        }
        String active = AtlasRegionCache.getActiveDimension();
        return active.isEmpty() ? AtlasSavedData.DEFAULT_DIMENSION : active;
    }

    public static void onForceClose() {
        AtlasStateManager.onServerForceClose();
    }

    public static void onForceClose(AtlasPayloads.ForceCloseAtlasPayload payload) {
        onForceClose();
    }

    public static void onSyncMeta(AtlasPayloads.SyncAtlasMetaS2CPayload payload) {
        if (AtlasSavedData.SHARED_DIMENSION.equals(payload.dimension())) {
            AtlasEditorState.loadSharedFromServer(payload.markers(), payload.strokes());
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && !payload.dimension().equals(mc.level.dimension().identifier().toString())) {
            return;
        }
        AtlasRegionCache.bindWorldAndDimension(payload.worldCacheId(), payload.dimension());
        AtlasEditorState.loadFromServer(payload.markers(), payload.strokes());
    }

    public static void onSyncChunks(AtlasPayloads.SyncAtlasChunksS2CPayload payload) {
        if (!payload.dimension().equals(currentDimensionKey())) {
            return;
        }
        AtlasRegionCache.ensureDimension(payload.dimension());
        for (AtlasPayloads.ChunkEntry entry : payload.entries()) {
            AtlasRegionCache.putChunk(entry.cx(), entry.cz(), entry.terrain());
        }
    }

    public static void onSyncSharePersonal(AtlasPayloads.SyncSharePersonalS2CPayload payload) {
        AtlasEditorState.setSharePersonalWithAll(payload.share());
    }

    public static void onSyncDeathPos(AtlasPayloads.SyncDeathPosS2CPayload payload) {
        AtlasLiveTracker.setDeathPos(payload.dimension(), payload.present(), payload.x(), payload.z());
    }

    public static void onSyncOtherPlayers(AtlasPayloads.SyncOtherPlayersS2CPayload payload) {
        AtlasLiveTracker.setSyncedOtherPlayers(payload.dimension(), payload.players());
    }

    public static void onSyncEntityAtlasData(AtlasPayloads.SyncEntityAtlasDataS2CPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(payload.entityId());
        if (entity instanceof Avatar avatar) {
            AtlasDataHolder.setAtlasSlot(avatar, payload.stack());
            AtlasDataHolder.setAtlasPhase(avatar, payload.phase());
        }
    }

    private static void sendToServer(CustomPacketPayload payload) {
        if (Minecraft.getInstance().getConnection() != null) {
            AtlasPlatform.INSTANCE.sendToServer(payload);
        }
    }

    public static void sendAtlasAction(AtlasPayloads.SetAtlasActionPayload.Action action) {
        sendToServer(new AtlasPayloads.SetAtlasActionPayload(action));
    }

    public static void sendSetSharePersonal(boolean share) {
        sendToServer(new AtlasPayloads.SetSharePersonalPayload(share));
    }

    public static void sendClearDeathPos() {
        sendToServer(new AtlasPayloads.ClearDeathPosPayload(currentDimensionKey()));
    }

    public static void sendAddStroke(MapStroke stroke) {
        sendToServer(new AtlasPayloads.AddStrokePayload(
                currentDimensionKey(),
                stroke.getPoints(),
                stroke.getColor(),
                stroke.getWidth(),
                stroke.isDye()
        ));
    }

    public static void sendReplaceStrokes(String dimension, List<MapStroke> strokes) {
        sendToServer(new AtlasPayloads.ReplaceStrokesPayload(dimension, strokes));
    }

    public static void sendUpsertMarker(MapMarker marker) {
        sendUpsertMarker(currentDimensionKey(), marker);
    }

    public static void sendUpsertMarker(String dimension, MapMarker marker) {
        sendToServer(new AtlasPayloads.UpsertMarkerPayload(
                dimension,
                marker.getId(),
                marker.getWorldX(),
                marker.getWorldZ(),
                marker.getType().ordinal(),
                marker.getLabel()
        ));
    }

    public static void sendRemoveMarker(String dimension, UUID id) {
        sendToServer(new AtlasPayloads.RemoveMarkerPayload(dimension, id));
    }

    public static void sendExploreChunks(String dimension, List<AtlasPayloads.ChunkEntry> entries) {
        if (!entries.isEmpty()) {
            sendToServer(new AtlasPayloads.ExploreChunksBatchPayload(dimension, entries));
        }
    }
}
