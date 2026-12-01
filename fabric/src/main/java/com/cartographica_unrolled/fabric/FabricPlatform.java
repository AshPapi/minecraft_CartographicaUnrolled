package com.cartographica_unrolled.fabric;

import com.cartographica_unrolled.platform.AtlasPlatform;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.Objects;
import java.util.function.Consumer;

public final class FabricPlatform implements AtlasPlatform {
    private static volatile Consumer<CustomPacketPayload> clientSender = payload -> {
        throw new IllegalStateException("Cannot send C2S payload from dedicated server");
    };

    public static void setClientSender(Consumer<CustomPacketPayload> sender) {
        clientSender = Objects.requireNonNull(sender, "sender");
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        clientSender.accept(payload);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    @Override
    public void sendToTrackingAndSelf(Entity entity, CustomPacketPayload payload) {
        if (entity.level().isClientSide()) {
            return;
        }
        boolean sentSelf = false;
        for (ServerPlayer tracker : PlayerLookup.tracking(entity)) {
            if (tracker == entity) {
                sentSelf = true;
            }
            ServerPlayNetworking.send(tracker, payload);
        }
        if (!sentSelf && entity instanceof ServerPlayer selfPlayer) {
            ServerPlayNetworking.send(selfPlayer, payload);
        }
    }
}
