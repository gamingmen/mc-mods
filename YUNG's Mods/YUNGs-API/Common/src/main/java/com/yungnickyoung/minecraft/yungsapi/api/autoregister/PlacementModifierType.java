package com.yungnickyoung.minecraft.yungsapi.api.autoregister;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;

/**
 * Wrapper for registering {@link PlacementModifier} types with AutoRegister.
 * <br />
 * As of Minecraft 26.3, vanilla registers the {@link MapCodec} of a placement modifier directly, and its own PlacementModifierType no longer exists.
 * A bare MapCodec does not tell AutoRegister which registry it belongs to, so this interface serves that purpose.
 * The {@link MapCodec} returned by {@link #codec()} is what ends up in the {@code minecraft:worldgen/placement_modifier_type} registry,
 * and must be the same instance returned by {@link PlacementModifier#codec()}.
 * <br />
 * Example usage:
 * <pre>
 * {@code
 * @AutoRegister("example")
 * public static final PlacementModifierType<ExamplePlacementModifier> EXAMPLE = () -> ExamplePlacementModifier.CODEC;
 * }
 * </pre>
 */
@FunctionalInterface
public interface PlacementModifierType<T extends PlacementModifier> {
    MapCodec<T> codec();
}
