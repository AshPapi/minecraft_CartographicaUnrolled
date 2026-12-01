package com.cartographica_unrolled.mixin;

import com.cartographica_unrolled.data.AtlasDataHolder;
import com.cartographica_unrolled.data.AtlasPhase;
import com.cartographica_unrolled.registry.ModItems;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Avatar.class)
public abstract class AvatarMixin implements AtlasDataHolder {
    @Unique
    private ItemStack cartographica_unrolled$atlasSlot;

    @Unique
    private AtlasPhase cartographica_unrolled$atlasPhase = AtlasPhase.CLOSED;

    @Override
    public ItemStack cartographica_unrolled$getAtlasSlot() {
        if (this.cartographica_unrolled$atlasSlot == null || this.cartographica_unrolled$atlasSlot.isEmpty()) {
            this.cartographica_unrolled$atlasSlot = ModItems.createRolledAtlasStack();
        }
        return this.cartographica_unrolled$atlasSlot;
    }

    @Override
    public void cartographica_unrolled$setAtlasSlot(ItemStack stack) {
        this.cartographica_unrolled$atlasSlot =
                (stack == null || stack.isEmpty()) ? ModItems.createRolledAtlasStack() : stack;
    }

    @Override
    public AtlasPhase cartographica_unrolled$getAtlasPhase() {
        return this.cartographica_unrolled$atlasPhase == null ? AtlasPhase.CLOSED : this.cartographica_unrolled$atlasPhase;
    }

    @Override
    public void cartographica_unrolled$setAtlasPhase(AtlasPhase phase) {
        this.cartographica_unrolled$atlasPhase = phase == null ? AtlasPhase.CLOSED : phase;
    }
}
