package com.yungnickyoung.minecraft.yungsbridges.module;

import com.yungnickyoung.minecraft.yungsapi.api.autoregister.AutoRegister;
import com.yungnickyoung.minecraft.yungsapi.api.autoregister.FeatureType;
import com.yungnickyoung.minecraft.yungsbridges.YungsBridgesCommon;
import com.yungnickyoung.minecraft.yungsbridges.world.feature.BridgeFeature;
import com.yungnickyoung.minecraft.yungsbridges.world.feature.MultipleAttemptSingleRandomFeature;

@AutoRegister(YungsBridgesCommon.MOD_ID)
public class FeatureModule {
    @AutoRegister("bridge")
    public static FeatureType<BridgeFeature> BRIDGE = () -> BridgeFeature.CODEC;

    @AutoRegister("multiple_attempt_single_random")
    public static FeatureType<MultipleAttemptSingleRandomFeature> MULTIPLE_ATTEMPT_SINGLE_RANDOM = () -> MultipleAttemptSingleRandomFeature.CODEC;
}
