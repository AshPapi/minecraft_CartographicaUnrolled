package com.cartographica_unrolled.inventory;

import com.cartographica_unrolled.data.AtlasDataHolder;
import com.cartographica_unrolled.item.RolledAtlasItem;
import com.cartographica_unrolled.network.ModNetworking;
import com.cartographica_unrolled.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class AtlasContainer implements Container {
    private final Player player;
    private ItemStack fallbackStack = ItemStack.EMPTY;

    public AtlasContainer(Player player) {
        this.player = player;
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return false;
    }

    @Override
    public ItemStack getItem(int slot) {
        if (slot != 0) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = AtlasDataHolder.getAtlasSlot(player);
        if (stack.isEmpty() || !(stack.getItem() instanceof RolledAtlasItem)) {
            if (this.fallbackStack.isEmpty()) {
                this.fallbackStack = ModItems.createRolledAtlasStack();
            }
            if (!player.level().isClientSide()) {
                AtlasDataHolder.setAtlasSlot(player, this.fallbackStack.copy());
                if (player instanceof ServerPlayer sp) {
                    ModNetworking.syncEntityAtlasData(sp);
                }
            }
            return this.fallbackStack;
        }
        return stack;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot == 0 && !stack.isEmpty() && stack.getItem() instanceof RolledAtlasItem) {
            ItemStack normalized = stack.copyWithCount(1);
            ItemStack previous = AtlasDataHolder.getAtlasSlot(player);
            if (!ItemStack.matches(previous, normalized)) {
                AtlasDataHolder.setAtlasSlot(player, normalized);
                if (!player.level().isClientSide() && player instanceof ServerPlayer sp) {
                    ModNetworking.syncEntityAtlasData(sp);
                }
            }
        }
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(Player player) {
        return this.player == player;
    }

    @Override
    public void clearContent() {
    }
}
