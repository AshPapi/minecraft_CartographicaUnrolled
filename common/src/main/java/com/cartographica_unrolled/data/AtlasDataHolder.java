package com.cartographica_unrolled.data;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

public interface AtlasDataHolder {
    ItemStack cartographica_unrolled$getAtlasSlot();

    void cartographica_unrolled$setAtlasSlot(ItemStack stack);

    AtlasPhase cartographica_unrolled$getAtlasPhase();

    void cartographica_unrolled$setAtlasPhase(AtlasPhase phase);

    static ItemStack getAtlasSlot(Entity entity) {
        return entity instanceof AtlasDataHolder holder ? holder.cartographica_unrolled$getAtlasSlot() : ItemStack.EMPTY;
    }

    static void setAtlasSlot(Entity entity, ItemStack stack) {
        if (entity instanceof AtlasDataHolder holder) {
            holder.cartographica_unrolled$setAtlasSlot(stack);
        }
    }

    static AtlasPhase getAtlasPhase(Entity entity) {
        return entity instanceof AtlasDataHolder holder ? holder.cartographica_unrolled$getAtlasPhase() : AtlasPhase.CLOSED;
    }

    static void setAtlasPhase(Entity entity, AtlasPhase phase) {
        if (entity instanceof AtlasDataHolder holder) {
            holder.cartographica_unrolled$setAtlasPhase(phase);
        }
    }
}
