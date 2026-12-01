package com.cartographica_unrolled.registry;

import com.cartographica_unrolled.CartographicaUnrolled;
import com.cartographica_unrolled.item.RolledAtlasItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;
import java.util.function.Supplier;

public class ModItems {
    public static final Identifier ROLLED_ATLAS_ID =
            Identifier.fromNamespaceAndPath(CartographicaUnrolled.MOD_ID, "rolled_atlas");
    public static final ResourceKey<Item> ROLLED_ATLAS_KEY =
            ResourceKey.create(Registries.ITEM, ROLLED_ATLAS_ID);

    private static volatile Supplier<RolledAtlasItem> rolledAtlasSupplier;

    public static final Supplier<RolledAtlasItem> ROLLED_ATLAS = () -> {
        Supplier<RolledAtlasItem> supplier = rolledAtlasSupplier;
        if (supplier == null) {
            throw new IllegalStateException("ModItems.ROLLED_ATLAS has not been bound");
        }
        return supplier.get();
    };

    public static void bindRolledAtlas(Supplier<RolledAtlasItem> supplier) {
        rolledAtlasSupplier = Objects.requireNonNull(supplier, "supplier");
    }

    public static RolledAtlasItem createRolledAtlasItem() {
        return new RolledAtlasItem(new Item.Properties().setId(ROLLED_ATLAS_KEY).stacksTo(1));
    }

    public static ItemStack createRolledAtlasStack() {
        return new ItemStack(ROLLED_ATLAS.get());
    }
}
