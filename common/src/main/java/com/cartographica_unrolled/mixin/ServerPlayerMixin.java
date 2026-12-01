package com.cartographica_unrolled.mixin;

import com.cartographica_unrolled.data.AtlasDataHolder;
import com.cartographica_unrolled.data.AtlasPhase;
import com.cartographica_unrolled.server.ServerEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @Inject(method = "restoreFrom(Lnet/minecraft/server/level/ServerPlayer;Z)V", at = @At("TAIL"))
    private void cartographica_unrolled$restoreAtlasData(ServerPlayer that, boolean alive, CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        ItemStack oldStack = AtlasDataHolder.getAtlasSlot(that);
        AtlasDataHolder.setAtlasSlot(self, oldStack.copy());
        AtlasDataHolder.setAtlasPhase(self, AtlasPhase.CLOSED);
        ServerEvents.onPlayerClone(self);
    }

    @Inject(method = "initMenu(Lnet/minecraft/world/inventory/AbstractContainerMenu;)V", at = @At("TAIL"))
    private void cartographica_unrolled$onInitMenu(AbstractContainerMenu menu, CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (menu != self.inventoryMenu) {
            ServerEvents.onContainerOpen(self);
        }
    }
}
