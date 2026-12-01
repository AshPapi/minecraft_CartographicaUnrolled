package com.cartographica_unrolled.server;

import com.cartographica_unrolled.data.AtlasDataHolder;
import com.cartographica_unrolled.data.AtlasPhase;
import com.cartographica_unrolled.data.AtlasSavedData;
import com.cartographica_unrolled.item.RolledAtlasItem;
import com.cartographica_unrolled.network.AtlasPayloads;
import com.cartographica_unrolled.network.ModNetworking;
import com.cartographica_unrolled.registry.ModItems;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ServerEvents {
    private static final Map<UUID, Integer> PHASE_TICKS = new ConcurrentHashMap<>();
    private static final Map<UUID, String> LAST_SYNCED_DIM = new ConcurrentHashMap<>();

    private static void setPlayerAtlasPhase(ServerPlayer player, AtlasPhase phase) {
        if (AtlasDataHolder.getAtlasPhase(player) != phase) {
            AtlasDataHolder.setAtlasPhase(player, phase);
            ModNetworking.syncEntityAtlasData(player);
        }
    }

    public static void ensureAtlasEquipped(ServerPlayer player) {
        ItemStack equipped = AtlasDataHolder.getAtlasSlot(player);
        if (equipped.isEmpty() || !(equipped.getItem() instanceof RolledAtlasItem)) {
            AtlasDataHolder.setAtlasSlot(player, ModItems.createRolledAtlasStack());
            player.inventoryMenu.broadcastChanges();
            ModNetworking.syncEntityAtlasData(player);
        }
    }

    public static void handleSetAtlasAction(AtlasPayloads.SetAtlasActionPayload payload, ServerPlayer player) {
        if (ModNetworking.allowAtlasAction(player.getUUID(), payload.action())) {
            handleClientAction(player, payload.action());
        }
    }

    public static void handleClientAction(ServerPlayer player, AtlasPayloads.SetAtlasActionPayload.Action action) {
        ensureAtlasEquipped(player);
        switch (action) {
            case START_UNFOLD -> startUnfold(player);
            case START_FOLD -> startFold(player);
            case FORCE_CLOSE -> abortAtlas(player, false);
        }
    }

    private static void startUnfold(ServerPlayer player) {
        AtlasPhase current = AtlasDataHolder.getAtlasPhase(player);
        if (current == AtlasPhase.FOLDING) {
            if (!AtlasPhase.canStartUnfolding(player)) {
                abortAtlas(player, true);
                return;
            }
            int foldElapsed = PHASE_TICKS.getOrDefault(player.getUUID(), 0);
            float progress = 1.0f - Mth.clamp(foldElapsed / (float) AtlasPhase.FOLD_TICKS, 0.0f, 1.0f);
            PHASE_TICKS.put(player.getUUID(), Math.round(progress * AtlasPhase.UNFOLD_TICKS));
            setPlayerAtlasPhase(player, AtlasPhase.UNFOLDING);
            return;
        }
        if (current != AtlasPhase.CLOSED || !AtlasPhase.canStartUnfolding(player)) {
            abortAtlas(player, true);
            return;
        }
        PHASE_TICKS.put(player.getUUID(), 0);
        setPlayerAtlasPhase(player, AtlasPhase.UNFOLDING);
        player.level().playSound(
                player,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.BOOK_PAGE_TURN,
                SoundSource.PLAYERS,
                0.85f,
                0.9f
        );
    }

    private static void startFold(ServerPlayer player) {
        AtlasPhase current = AtlasDataHolder.getAtlasPhase(player);
        if (current == AtlasPhase.READING_UI) {
            PHASE_TICKS.put(player.getUUID(), 0);
            setPlayerAtlasPhase(player, AtlasPhase.FOLDING);
            player.level().playSound(
                    player,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    SoundEvents.BOOK_PAGE_TURN,
                    SoundSource.PLAYERS,
                    0.8f,
                    1.15f
            );
        } else if (current == AtlasPhase.UNFOLDING) {
            int unfolded = PHASE_TICKS.getOrDefault(player.getUUID(), AtlasPhase.UNFOLD_TICKS);
            float ratio = Mth.clamp(unfolded / (float) AtlasPhase.UNFOLD_TICKS, 0.0f, 1.0f);
            int startFoldTick = Mth.clamp(Math.round((1.0f - ratio) * AtlasPhase.FOLD_TICKS), 0, AtlasPhase.FOLD_TICKS - 1);
            PHASE_TICKS.put(player.getUUID(), startFoldTick);
            setPlayerAtlasPhase(player, AtlasPhase.FOLDING);
        }
    }

    public static void abortAtlas(ServerPlayer player, boolean notifyClient) {
        PHASE_TICKS.remove(player.getUUID());
        setPlayerAtlasPhase(player, AtlasPhase.CLOSED);
        if (notifyClient) {
            ModNetworking.sendForceClose(player);
        }
    }

    public static void onStartTracking(Entity target, ServerPlayer observer) {
        if (target instanceof Avatar avatar) {
            ModNetworking.syncEntityAtlasDataTo(avatar, observer);
        }
    }

    public static void onPlayerLoggedIn(ServerPlayer player) {
        ensureAtlasEquipped(player);
        ModNetworking.syncEntityAtlasData(player);
        ModNetworking.syncAtlasToPlayer(player);
        LAST_SYNCED_DIM.put(player.getUUID(), player.level().dimension().identifier().toString());
    }

    public static void onPlayerRespawn(ServerPlayer player) {
        ensureAtlasEquipped(player);
        ModNetworking.syncEntityAtlasData(player);
        String currentDim = player.level().dimension().identifier().toString();
        boolean includeChunks = !currentDim.equals(LAST_SYNCED_DIM.get(player.getUUID()));
        ModNetworking.syncAtlasToPlayer(player, includeChunks);
        if (includeChunks) {
            LAST_SYNCED_DIM.put(player.getUUID(), currentDim);
        }
    }

    public static void onPlayerClone(ServerPlayer player) {
        ensureAtlasEquipped(player);
    }

    public static void onPlayerTickPost(ServerPlayer player) {
        ModNetworking.tickChunkSync(player);
        if ((player.tickCount % 20) == 0) {
            ensureAtlasEquipped(player);
        } else if ((player.tickCount % 20) == 10) {
            ModNetworking.syncOtherPlayersTo(player);
        }
        AtlasPhase phase = AtlasDataHolder.getAtlasPhase(player);
        if (phase == AtlasPhase.CLOSED) {
            return;
        }
        if (!AtlasPhase.canKeepUsing(player)) {
            abortAtlas(player, true);
            return;
        }

        int ticks = PHASE_TICKS.getOrDefault(player.getUUID(), 0) + 1;
        PHASE_TICKS.put(player.getUUID(), ticks);

        if (phase == AtlasPhase.UNFOLDING && ticks >= AtlasPhase.UNFOLD_TICKS) {
            PHASE_TICKS.put(player.getUUID(), 0);
            setPlayerAtlasPhase(player, AtlasPhase.READING_UI);
        } else if (phase == AtlasPhase.FOLDING && ticks >= AtlasPhase.FOLD_TICKS) {
            PHASE_TICKS.remove(player.getUUID());
            setPlayerAtlasPhase(player, AtlasPhase.CLOSED);
        }
    }

    public static void onPlayerIncomingDamage(ServerPlayer player) {
        if (AtlasDataHolder.getAtlasPhase(player) != AtlasPhase.CLOSED) {
            abortAtlas(player, true);
        }
    }

    public static void onPlayerDeath(ServerPlayer player) {
        ensureAtlasEquipped(player);
        if (AtlasDataHolder.getAtlasPhase(player) != AtlasPhase.CLOSED) {
            abortAtlas(player, true);
        }
        if (player.level() instanceof ServerLevel serverLevel) {
            String dim = AtlasSavedData.dimensionKey(serverLevel);
            AtlasSavedData data = AtlasSavedData.get(serverLevel);
            data.setDeathPos(player.getUUID(), dim, player.getX(), player.getZ());
            ModNetworking.sendDeathPos(player, dim, new AtlasSavedData.DeathPos(player.getX(), player.getZ()));
        }
    }

    public static void onContainerOpen(ServerPlayer player) {
        if (AtlasDataHolder.getAtlasPhase(player) != AtlasPhase.CLOSED) {
            abortAtlas(player, true);
        }
    }

    public static void onPlayerLoggedOut(ServerPlayer player) {
        abortAtlas(player, false);
        UUID playerId = player.getUUID();
        LAST_SYNCED_DIM.remove(playerId);
        ModNetworking.clearChunkSync(playerId);
    }

    public static void onDimensionChange(ServerPlayer player, ResourceKey<Level> fromDim) {
        ensureAtlasEquipped(player);
        if (AtlasDataHolder.getAtlasPhase(player) != AtlasPhase.CLOSED) {
            abortAtlas(player, true);
        }
        ModNetworking.syncEntityAtlasData(player);
        ModNetworking.recordDimensionChange(player, fromDim.identifier().toString());
        ModNetworking.syncAtlasToPlayer(player, true);
        LAST_SYNCED_DIM.put(player.getUUID(), player.level().dimension().identifier().toString());
    }

    public static void onServerStopping() {
        PHASE_TICKS.clear();
        LAST_SYNCED_DIM.clear();
        ModNetworking.clearAllChunkSyncs();
    }
}
