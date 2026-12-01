package com.cartographica_unrolled.network;

import com.cartographica_unrolled.data.AtlasDataHolder;
import com.cartographica_unrolled.data.AtlasSavedData;
import com.cartographica_unrolled.data.MapMarker;
import com.cartographica_unrolled.data.MapStroke;
import com.cartographica_unrolled.platform.AtlasPlatform;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ModNetworking {
    public static final String PROTOCOL_VERSION = "4";

    private record PortalOrigin(String dim, int cx, int cz, long gameTime) {}

    private static final class PlayerRateState {
        long windowSec;
        int editWeight;
        long lastActionNanos;
        long lastShareToggleNanos;
    }

    @FunctionalInterface
    private interface EditHandler {
        void apply(ServerPlayer sp, ServerLevel level, String dim, AtlasSavedData data);
    }

    private static final Map<UUID, PlayerRateState> PLAYER_RATE_LIMITS = new ConcurrentHashMap<>();
    private static final Map<UUID, PortalOrigin> LAST_PORTALS = new ConcurrentHashMap<>();
    private static final Map<UUID, PortalOrigin> LAST_POSITIONS = new ConcurrentHashMap<>();

    private ModNetworking() {
    }

    private static boolean allowEditPacket(UUID playerId, int weight) {
        PlayerRateState state = PLAYER_RATE_LIMITS.computeIfAbsent(playerId, k -> new PlayerRateState());
        long nowSec = System.nanoTime() / 1_000_000_000L;
        synchronized (state) {
            if (state.windowSec != nowSec) {
                state.windowSec = nowSec;
                state.editWeight = 0;
            }
            if (state.editWeight + weight > 45) {
                return false;
            }
            state.editWeight += weight;
            return true;
        }
    }

    public static boolean allowAtlasAction(UUID playerId, AtlasPayloads.SetAtlasActionPayload.Action action) {
        if (action == AtlasPayloads.SetAtlasActionPayload.Action.FORCE_CLOSE) {
            return true;
        }
        PlayerRateState state = PLAYER_RATE_LIMITS.computeIfAbsent(playerId, k -> new PlayerRateState());
        long now = System.nanoTime();
        synchronized (state) {
            if (now - state.lastActionNanos < 75_000_000L) {
                return false;
            }
            state.lastActionNanos = now;
            return true;
        }
    }

    private static boolean allowShareToggle(UUID playerId) {
        PlayerRateState state = PLAYER_RATE_LIMITS.computeIfAbsent(playerId, k -> new PlayerRateState());
        long now = System.nanoTime();
        synchronized (state) {
            if (now - state.lastShareToggleNanos < 250_000_000L) {
                return false;
            }
            state.lastShareToggleNanos = now;
            return true;
        }
    }

    private static void applyEdit(
            ServerPlayer sp,
            int weight,
            String rawDim,
            boolean allowShared,
            EditHandler handler
    ) {
        if (!allowEditPacket(sp.getUUID(), weight)) {
            return;
        }
        String dim = resolveEditDimension(sp, rawDim);
        if (dim == null || (!allowShared && AtlasSavedData.SHARED_DIMENSION.equals(dim))) {
            return;
        }
        ServerLevel level = sp.level();
        handler.apply(sp, level, dim, AtlasSavedData.get(level));
    }

    public static void handleAddStroke(AtlasPayloads.AddStrokePayload payload, ServerPlayer player) {
        applyEdit(player, 1, payload.dimension(), true, (sp, level, dim, data) -> {
            if (payload.points().isEmpty() || !Float.isFinite(payload.width())) {
                return;
            }
            for (MapStroke.Point pt : payload.points()) {
                if (!isValidWorldCoord(pt.x()) || !isValidWorldCoord(pt.z())) {
                    return;
                }
            }
            AtlasSavedData.DimensionAtlasData dimData = resolveTargetData(data, sp, dim);
            if (dimData.strokes().size() >= AtlasPayloads.MAX_STROKES) {
                return;
            }
            float clampedWidth = Mth.clamp(payload.width(), 0.25f, 32.0f);
            boolean shared = AtlasSavedData.SHARED_DIMENSION.equals(dim);
            dimData.strokes().add(new MapStroke(
                    payload.points(),
                    payload.color(),
                    clampedWidth,
                    payload.isDye(),
                    shared ? sp.getUUID() : null,
                    shared ? sp.getName().getString() : null
            ));
            data.setDirty();
            AtlasServerSync.broadcastSharedIfNeeded(sp, dim, data);
        });
    }

    public static void handleReplaceStrokes(AtlasPayloads.ReplaceStrokesPayload payload, ServerPlayer player) {
        applyEdit(player, 5, payload.dimension(), true, (sp, level, dim, data) -> {
            for (MapStroke s : payload.strokes()) {
                if (!isValidStroke(s)) {
                    return;
                }
            }
            AtlasSavedData.DimensionAtlasData dimData = resolveTargetData(data, sp, dim);
            if (AtlasSavedData.SHARED_DIMENSION.equals(dim)) {
                UUID me = sp.getUUID();
                String myName = sp.getName().getString();
                dimData.strokes().removeIf(s -> s.getAuthorUuid() == null || me.equals(s.getAuthorUuid()));
                int remain = Math.max(0, AtlasPayloads.MAX_STROKES - dimData.strokes().size());
                int addCount = Math.min(payload.strokes().size(), remain);
                for (int i = 0; i < addCount; i++) {
                    MapStroke src = payload.strokes().get(i);
                    dimData.strokes().add(new MapStroke(src.getPoints(), src.getColor(), src.getWidth(), src.isDye(), me, myName));
                }
            } else {
                dimData.strokes().clear();
                dimData.strokes().addAll(payload.strokes());
            }
            data.setDirty();
            AtlasServerSync.broadcastSharedIfNeeded(sp, dim, data);
        });
    }

    public static void handleUpsertMarker(AtlasPayloads.UpsertMarkerPayload payload, ServerPlayer player) {
        applyEdit(player, 1, payload.dimension(), true, (sp, level, dim, data) -> {
            if (!isValidWorldCoord(payload.x()) || !isValidWorldCoord(payload.z())) {
                return;
            }
            MapMarker.BannerType[] types = MapMarker.BannerType.values();
            if (payload.typeOrd() < 0 || payload.typeOrd() >= types.length) {
                return;
            }
            AtlasSavedData.DimensionAtlasData dimData = resolveTargetData(data, sp, dim);
            List<MapMarker> markers = dimData.markers();
            boolean shared = AtlasSavedData.SHARED_DIMENSION.equals(dim);
            UUID me = sp.getUUID();
            String safeLabel = sanitizeLabel(payload.label());
            for (MapMarker m : markers) {
                if (!m.getId().equals(payload.id())) {
                    continue;
                }
                if (shared && m.getAuthorUuid() != null && !me.equals(m.getAuthorUuid())) {
                    return;
                }
                m.setLabel(safeLabel);
                data.setDirty();
                AtlasServerSync.broadcastSharedIfNeeded(sp, dim, data);
                return;
            }
            if (markers.size() >= 1024) {
                return;
            }
            markers.add(new MapMarker(
                    payload.id(),
                    payload.x(),
                    payload.z(),
                    types[payload.typeOrd()],
                    safeLabel,
                    shared ? me : null,
                    shared ? sp.getName().getString() : null
            ));
            data.setDirty();
            AtlasServerSync.broadcastSharedIfNeeded(sp, dim, data);
        });
    }

    public static void handleRemoveMarker(AtlasPayloads.RemoveMarkerPayload payload, ServerPlayer player) {
        applyEdit(player, 1, payload.dimension(), true, (sp, level, dim, data) -> {
            AtlasSavedData.DimensionAtlasData dimData = resolveTargetData(data, sp, dim);
            boolean shared = AtlasSavedData.SHARED_DIMENSION.equals(dim);
            UUID me = sp.getUUID();
            boolean removed = dimData.markers().removeIf(m ->
                    m.getId().equals(payload.id())
                            && (!shared || m.getAuthorUuid() == null || me.equals(m.getAuthorUuid()))
            );
            if (removed) {
                data.setDirty();
                AtlasServerSync.broadcastSharedIfNeeded(sp, dim, data);
            }
        });
    }

    public static void handleExploreChunks(AtlasPayloads.ExploreChunksBatchPayload payload, ServerPlayer player) {
        ServerLevel level = player.level();
        String targetDim = resolveDimension(level, payload.dimension());
        if (targetDim == null || AtlasSavedData.SHARED_DIMENSION.equals(targetDim)) {
            return;
        }
        boolean currentDim = AtlasSavedData.dimensionKey(level).equals(targetDim);
        int pcx = player.chunkPosition().x();
        int pcz = player.chunkPosition().z();
        AtlasSavedData data = AtlasSavedData.get(level);
        AtlasSavedData.DimensionAtlasData dimData = data.getOrCreate(player.getUUID(), targetDim);
        boolean changed = false;
        for (AtlasPayloads.ChunkEntry entry : payload.entries()) {
            boolean inRange = currentDim
                    ? (Math.abs((long) entry.cx() - pcx) <= 36 && Math.abs((long) entry.cz() - pcz) <= 36)
                    : isRecentPortalChunk(player.getUUID(), targetDim, entry.cx(), entry.cz(), level.getGameTime());
            if (inRange && dimData.putChunkIfChanged(entry.cx(), entry.cz(), entry.terrain(), 32768)) {
                changed = true;
            }
        }
        if (changed) {
            data.setDirty();
        }
    }

    public static void handleSetSharePersonal(AtlasPayloads.SetSharePersonalPayload payload, ServerPlayer player) {
        if (!allowShareToggle(player.getUUID())) {
            return;
        }
        ServerLevel level = player.level();
        AtlasSavedData data = AtlasSavedData.get(level);
        if (data.isSharingPersonal(player.getUUID()) == payload.share()) {
            return;
        }
        data.setSharingPersonal(player.getUUID(), payload.share());
        data.setDirty();
        AtlasServerSync.broadcastSharedToAll(level, data);
    }

    public static void handleClearDeathPos(AtlasPayloads.ClearDeathPosPayload payload, ServerPlayer player) {
        applyEdit(player, 1, payload.dimension(), false, (sp, level, dim, data) -> {
            data.clearDeathPos(sp.getUUID(), dim);
            AtlasServerSync.sendDeathPos(sp, dim, null);
        });
    }

    private static boolean isRecentPortalChunk(UUID playerId, String dim, int cx, int cz, long currentGameTime) {
        PortalOrigin origin = LAST_PORTALS.get(playerId);
        if (origin == null || !origin.dim().equals(dim) || currentGameTime - origin.gameTime() > 300L) {
            return false;
        }
        return Math.abs((long) cx - origin.cx()) <= 36 && Math.abs((long) cz - origin.cz()) <= 36;
    }

    private static boolean isValidWorldCoord(double v) {
        return Double.isFinite(v) && Math.abs(v) <= 30_000_000.0;
    }

    private static boolean isValidStroke(MapStroke s) {
        if (s == null || !Float.isFinite(s.getWidth()) || s.getWidth() <= 0.0f || s.getWidth() > 64.0f) {
            return false;
        }
        List<MapStroke.Point> pts = s.getPoints();
        if (pts == null || pts.isEmpty()) {
            return false;
        }
        for (MapStroke.Point pt : pts) {
            if (!isValidWorldCoord(pt.x()) || !isValidWorldCoord(pt.z())) {
                return false;
            }
        }
        return true;
    }

    private static AtlasSavedData.DimensionAtlasData resolveTargetData(AtlasSavedData data, ServerPlayer sp, String dim) {
        return AtlasSavedData.SHARED_DIMENSION.equals(dim)
                ? data.getSharedData(AtlasSavedData.dimensionKey(sp.level()))
                : data.getOrCreate(sp.getUUID(), dim);
    }

    private static @Nullable String resolveEditDimension(ServerPlayer sp, String requested) {
        String currentDim = AtlasSavedData.dimensionKey(sp.level());
        if (requested == null || requested.isEmpty() || currentDim.equals(requested)) {
            return currentDim;
        }
        return AtlasSavedData.SHARED_DIMENSION.equals(requested) ? AtlasSavedData.SHARED_DIMENSION : null;
    }

    private static @Nullable String resolveDimension(ServerLevel level, String requested) {
        if (requested == null || requested.isEmpty()) {
            return AtlasSavedData.dimensionKey(level);
        }
        if (AtlasSavedData.SHARED_DIMENSION.equals(requested)) {
            return AtlasSavedData.SHARED_DIMENSION;
        }
        if (Identifier.tryParse(requested) == null) {
            return null;
        }
        for (ServerLevel serverLevel : level.getServer().getAllLevels()) {
            if (AtlasSavedData.dimensionKey(serverLevel).equals(requested)) {
                return requested;
            }
        }
        return null;
    }

    private static String sanitizeLabel(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(32);
        int count = 0;
        for (int i = 0; i < raw.length() && count < 32; ) {
            int cp = raw.codePointAt(i);
            i += Character.charCount(cp);
            if (!Character.isISOControl(cp)) {
                sb.appendCodePoint(cp);
                count++;
            }
        }
        return sb.toString();
    }

    public static void sendDeathPos(ServerPlayer player, String dim, AtlasSavedData.@Nullable DeathPos deathPos) {
        AtlasServerSync.sendDeathPos(player, dim, deathPos);
    }

    public static void syncOtherPlayersTo(ServerPlayer viewer) {
        AtlasServerSync.syncOtherPlayersTo(viewer, false);
    }

    public static void sendForceClose(ServerPlayer player) {
        AtlasServerSync.sendForceClose(player);
    }

    public static void recordDimensionChange(ServerPlayer player, String fromDimKey) {
        PortalOrigin prev = LAST_POSITIONS.get(player.getUUID());
        if (prev != null && prev.dim().equals(fromDimKey)) {
            LAST_PORTALS.put(player.getUUID(), new PortalOrigin(fromDimKey, prev.cx(), prev.cz(), player.level().getGameTime()));
        }
    }

    public static void clearChunkSync(UUID playerId) {
        AtlasServerSync.clearPlayer(playerId);
        PLAYER_RATE_LIMITS.remove(playerId);
        LAST_PORTALS.remove(playerId);
        LAST_POSITIONS.remove(playerId);
    }

    public static void clearAllChunkSyncs() {
        AtlasServerSync.clearAll();
        PLAYER_RATE_LIMITS.clear();
        LAST_PORTALS.clear();
        LAST_POSITIONS.clear();
    }

    public static void tickChunkSync(ServerPlayer player) {
        UUID playerId = player.getUUID();
        String currentDim = player.level().dimension().identifier().toString();
        int cx = player.chunkPosition().x();
        int cz = player.chunkPosition().z();
        PortalOrigin prevPos = LAST_POSITIONS.get(playerId);
        if (prevPos == null || prevPos.cx() != cx || prevPos.cz() != cz || !prevPos.dim().equals(currentDim)) {
            LAST_POSITIONS.put(playerId, new PortalOrigin(currentDim, cx, cz, player.level().getGameTime()));
        }
        AtlasServerSync.tickChunkSync(player);
    }

    public static void syncAtlasToPlayer(ServerPlayer player) {
        AtlasServerSync.syncAtlasToPlayer(player, true);
    }

    public static void syncAtlasToPlayer(ServerPlayer player, boolean includeChunks) {
        AtlasServerSync.syncAtlasToPlayer(player, includeChunks);
    }

    public static void syncEntityAtlasData(Avatar avatar) {
        AtlasPayloads.SyncEntityAtlasDataS2CPayload payload = new AtlasPayloads.SyncEntityAtlasDataS2CPayload(
                avatar.getId(),
                AtlasDataHolder.getAtlasSlot(avatar),
                AtlasDataHolder.getAtlasPhase(avatar)
        );
        AtlasPlatform.INSTANCE.sendToTrackingAndSelf(avatar, payload);
    }

    public static void syncEntityAtlasDataTo(Avatar target, ServerPlayer observer) {
        AtlasPayloads.SyncEntityAtlasDataS2CPayload payload = new AtlasPayloads.SyncEntityAtlasDataS2CPayload(
                target.getId(),
                AtlasDataHolder.getAtlasSlot(target),
                AtlasDataHolder.getAtlasPhase(target)
        );
        AtlasPlatform.INSTANCE.sendToPlayer(observer, payload);
    }
}
