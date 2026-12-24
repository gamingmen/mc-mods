package com.yungnickyoung.minecraft.yungsapi.api.autoregister;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Wrapper for registering {@link Feature} types with AutoRegister.
 * <br />
 * As of Minecraft 26.3, vanilla registers the {@link MapCodec} of a feature directly, and features themselves are data-driven.
 * A bare MapCodec does not tell AutoRegister which registry it belongs to, so this interface serves that purpose.
 * The {@link MapCodec} returned by {@link #codec()} is what ends up in the {@code minecraft:worldgen/feature_type} registry,
 * and must be the same instance returned by {@link Feature#codec()}.
 * <br />
 * Example usage:
 * <pre>
 * {@code
 * @AutoRegister("example")
 * public static final FeatureType<ExampleFeature> EXAMPLE = () -> ExampleFeature.CODEC;
 * }
 * </pre>
 */
@FunctionalInterface
public interface FeatureType<T extends Feature> {
    MapCodec<T> codec();
}
