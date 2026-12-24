package com.yungnickyoung.minecraft.yungsapi.api.autoregister;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;

/**
 * Wrapper for registering {@link StructureProcessor} types with AutoRegister.
 * <br />
 * As of Minecraft 26.3, vanilla registers the {@link MapCodec} of a structure processor directly, and its own StructureProcessorType no longer carries a codec.
 * A bare MapCodec does not tell AutoRegister which registry it belongs to, so this interface serves that purpose.
 * The {@link MapCodec} returned by {@link #codec()} is what ends up in the {@code minecraft:worldgen/structure_processor} registry,
 * and must be the same instance returned by {@link StructureProcessor#codec()}.
 * <br />
 * Example usage:
 * <pre>
 * {@code
 * @AutoRegister("example")
 * public static final StructureProcessorType<ExampleStructureProcessor> EXAMPLE = () -> ExampleStructureProcessor.CODEC;
 * }
 * </pre>
 */
@FunctionalInterface
public interface StructureProcessorType<T extends StructureProcessor> {
    MapCodec<T> codec();
}
