package com.yungnickyoung.minecraft.yungsapi.api.autoregister;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/**
 * Wrapper for registering {@link StructurePlacement} types with AutoRegister.
 * <br />
 * As of Minecraft 26.3, vanilla registers the {@link MapCodec} of a structure placement directly, and its own StructurePlacementType no longer exists.
 * A bare MapCodec does not tell AutoRegister which registry it belongs to, so this interface serves that purpose.
 * The {@link MapCodec} returned by {@link #codec()} is what ends up in the {@code minecraft:worldgen/structure_placement} registry,
 * and must be the same instance returned by {@link StructurePlacement#codec()}.
 * <br />
 * Example usage:
 * <pre>
 * {@code
 * @AutoRegister("example")
 * public static final StructurePlacementType<ExampleStructurePlacement> EXAMPLE = () -> ExampleStructurePlacement.CODEC;
 * }
 * </pre>
 */
@FunctionalInterface
public interface StructurePlacementType<T extends StructurePlacement> {
    MapCodec<T> codec();
}
