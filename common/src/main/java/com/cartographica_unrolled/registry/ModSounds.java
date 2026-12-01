package com.cartographica_unrolled.registry;

import com.cartographica_unrolled.CartographicaUnrolled;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import java.util.Objects;
import java.util.function.Supplier;

public final class ModSounds {
    public static final Identifier BRUSH_PAINT_ID =
            Identifier.fromNamespaceAndPath(CartographicaUnrolled.MOD_ID, "brush_paint");
    public static final Identifier ERASER_RUB_ID =
            Identifier.fromNamespaceAndPath(CartographicaUnrolled.MOD_ID, "eraser_rub");
    public static final Identifier MARKER_PLACE_ID =
            Identifier.fromNamespaceAndPath(CartographicaUnrolled.MOD_ID, "marker_place");
    public static final Identifier MARKER_REMOVE_ID =
            Identifier.fromNamespaceAndPath(CartographicaUnrolled.MOD_ID, "marker_remove");

    private static volatile Supplier<SoundEvent> brushPaintSupplier;
    private static volatile Supplier<SoundEvent> eraserRubSupplier;
    private static volatile Supplier<SoundEvent> markerPlaceSupplier;
    private static volatile Supplier<SoundEvent> markerRemoveSupplier;

    public static final Supplier<SoundEvent> BRUSH_PAINT = () -> requireBound(brushPaintSupplier, "BRUSH_PAINT").get();
    public static final Supplier<SoundEvent> ERASER_RUB = () -> requireBound(eraserRubSupplier, "ERASER_RUB").get();
    public static final Supplier<SoundEvent> MARKER_PLACE = () -> requireBound(markerPlaceSupplier, "MARKER_PLACE").get();
    public static final Supplier<SoundEvent> MARKER_REMOVE = () -> requireBound(markerRemoveSupplier, "MARKER_REMOVE").get();

    private ModSounds() {
    }

    public static SoundEvent createSoundEvent(Identifier id) {
        return SoundEvent.createVariableRangeEvent(id);
    }

    public static void bind(
            Supplier<SoundEvent> brushPaint,
            Supplier<SoundEvent> eraserRub,
            Supplier<SoundEvent> markerPlace,
            Supplier<SoundEvent> markerRemove
    ) {
        brushPaintSupplier = Objects.requireNonNull(brushPaint, "brushPaint");
        eraserRubSupplier = Objects.requireNonNull(eraserRub, "eraserRub");
        markerPlaceSupplier = Objects.requireNonNull(markerPlace, "markerPlace");
        markerRemoveSupplier = Objects.requireNonNull(markerRemove, "markerRemove");
    }

    private static Supplier<SoundEvent> requireBound(Supplier<SoundEvent> supplier, String name) {
        if (supplier == null) {
            throw new IllegalStateException("ModSounds." + name + " has not been bound");
        }
        return supplier;
    }
}
