package com.cartographica_unrolled.mixin;

import com.cartographica_unrolled.data.AtlasDataHolder;
import com.cartographica_unrolled.item.RolledAtlasItem;
import com.cartographica_unrolled.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "addAdditionalSaveData(Lnet/minecraft/world/level/storage/ValueOutput;)V", at = @At("TAIL"))
    private void cartographica_unrolled$saveAtlasSlot(ValueOutput output, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        ItemStack stack = AtlasDataHolder.getAtlasSlot(self);
        if (stack.isEmpty()) {
            stack = ModItems.createRolledAtlasStack();
        }
        output.store("cartographica_unrolled:atlas_slot", ItemStack.OPTIONAL_CODEC, stack);
    }

    @Inject(method = "readAdditionalSaveData(Lnet/minecraft/world/level/storage/ValueInput;)V", at = @At("TAIL"))
    private void cartographica_unrolled$loadAtlasSlot(ValueInput input, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        Optional<ItemStack> loaded = input.read("cartographica_unrolled:atlas_slot", ItemStack.OPTIONAL_CODEC);
        if (loaded.isEmpty()) {
            loaded = cartographica_unrolled$readLegacyAttachment(input);
        }
        if (loaded.isPresent()) {
            ItemStack stack = loaded.get();
            AtlasDataHolder.setAtlasSlot(self, stack.isEmpty() ? ModItems.createRolledAtlasStack() : stack);
        }
    }

    @Unique
    private static Optional<ItemStack> cartographica_unrolled$readLegacyAttachment(ValueInput input) {
        return input.child("neoforge:attachments")
                .flatMap(att -> att.child("cartographica_unrolled:atlas_slot"))
                .flatMap(slot -> slot.read("item", ItemStack.OPTIONAL_CODEC));
    }

    @Inject(
            method = "dropEquipment(Lnet/minecraft/server/level/ServerLevel;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;dropAll()V")
    )
    private void cartographica_unrolled$preventAtlasDropOnDeath(ServerLevel level, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        Inventory inventory = self.getInventory();
        int size = inventory.getContainerSize();
        for (int i = 0; i < size; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof RolledAtlasItem) {
                inventory.setItem(i, ItemStack.EMPTY);
            }
        }
    }
}
