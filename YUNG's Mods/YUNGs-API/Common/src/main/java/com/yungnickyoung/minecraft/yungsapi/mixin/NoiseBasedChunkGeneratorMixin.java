package com.yungnickyoung.minecraft.yungsapi.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.yungnickyoung.minecraft.yungsapi.world.structure.terrainadaptation.aquiferoverride.AquiferOverrideMask;
import com.yungnickyoung.minecraft.yungsapi.world.structure.terrainadaptation.aquiferoverride.AquiferOverrideMaskSupplier;
import com.yungnickyoung.minecraft.yungsapi.world.structure.terrainadaptation.aquiferoverride.SolidifyAquiferOverride;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseBasedChunkGeneratorMixin {
    @Shadow
    @Final
    private Holder<NoiseGeneratorSettings> settings;

    /**
     * Modify water/lava from aquifers in positions that are also carved by EnhancedTerrainAdaptations.
     * Note that this only ends up being applied if the EnhancedTerrainAdaptation has the "aquifer_override" property set.
     */
    @WrapOperation(method = "doFill", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/Aquifer;computeSubstance(IIID)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState yungsapi_dontFillMarkedPositions(Aquifer aquifer, int blockX, int blockY, int blockZ, double density, Operation<BlockState> original, @Local(argsOnly = true) NoiseChunk noiseChunk) {
        BlockState retVal = original.call(aquifer, blockX, blockY, blockZ, density);
        if (retVal != null && (retVal.is(Blocks.WATER) || retVal.is(Blocks.LAVA))) {
            DensityVolume volume = noiseChunk.volume();
            AquiferOverrideMask mask = ((AquiferOverrideMaskSupplier) noiseChunk).getOrCreateAquiferOverrideMask(() -> new AquiferOverrideMask(volume.sizeY(), volume.minBlockY()));

            // Special handling for SolidifyAquiferOverride
            if (mask.getAquiferOverride() instanceof SolidifyAquiferOverride solidifyAquiferOverride) {
                solidifyAquiferOverride.setSolidBlockState(this.settings.value().defaultBlock());
            }

            return mask.getBlockStateForPos(blockX, blockY, blockZ, retVal);
        }
        return retVal;
    }
}
