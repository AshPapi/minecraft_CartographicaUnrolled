package com.cartographica_unrolled.platform;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.ServiceLoader;

public interface AtlasPlatform {
    AtlasPlatform INSTANCE = ServiceLoader.load(AtlasPlatform.class, AtlasPlatform.class.getClassLoader())
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No AtlasPlatform implementation found"));

    void sendToServer(CustomPacketPayload payload);

    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    void sendToTrackingAndSelf(Entity entity, CustomPacketPayload payload);
}
