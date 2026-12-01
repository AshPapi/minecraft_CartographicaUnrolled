package com.cartographica_unrolled.neoforge;

import com.cartographica_unrolled.server.ServerEvents;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class NeoForgeServerEvents {
    private NeoForgeServerEvents() {
    }

    public static void register(IEventBus eventBus) {
        eventBus.addListener(PlayerEvent.StartTracking.class, event -> {
            if (event.getEntity() instanceof ServerPlayer observer) {
                ServerEvents.onStartTracking(event.getTarget(), observer);
            }
        });
        eventBus.addListener(PlayerEvent.PlayerLoggedInEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                ServerEvents.onPlayerLoggedIn(player);
            }
        });
        eventBus.addListener(PlayerEvent.PlayerRespawnEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                ServerEvents.onPlayerRespawn(player);
            }
        });
        eventBus.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                ServerEvents.onPlayerLoggedOut(player);
            }
        });
        eventBus.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                ServerEvents.onDimensionChange(player, event.getFrom());
            }
        });
        eventBus.addListener(PlayerTickEvent.Post.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                ServerEvents.onPlayerTickPost(player);
            }
        });
        eventBus.addListener(LivingIncomingDamageEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                ServerEvents.onPlayerIncomingDamage(player);
            }
        });
        eventBus.addListener(LivingDeathEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                ServerEvents.onPlayerDeath(player);
            }
        });
        eventBus.addListener(ServerStoppingEvent.class, event -> ServerEvents.onServerStopping());
    }
}
