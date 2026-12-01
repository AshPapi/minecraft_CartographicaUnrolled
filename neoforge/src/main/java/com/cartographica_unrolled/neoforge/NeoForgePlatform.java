package com.cartographica_unrolled.neoforge;

import com.cartographica_unrolled.platform.AtlasPlatform;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Objects;
import java.util.function.Consumer;

public final class NeoForgePlatform implements AtlasPlatform {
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
        PacketDistributor.sendToPlayer(player, payload);
    }

    @Override
    public void sendToTrackingAndSelf(Entity entity, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, payload);
    }
}
