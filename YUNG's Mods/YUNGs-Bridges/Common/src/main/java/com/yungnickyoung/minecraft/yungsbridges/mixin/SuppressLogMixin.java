package com.yungnickyoung.minecraft.yungsbridges.mixin;

import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Util.class)
public class SuppressLogMixin {
    @Inject(method = "logAndPauseIfInIde(Ljava/lang/String;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private static void yungsbridges_supressLog(String string, CallbackInfo ci) {
        // Long bridges check (and may build into) chunks beyond the neighboring ones. As of 26.3 the check alone is also logged.
        if ((string.startsWith("Detected setBlock in a far chunk") || string.startsWith("Detected unsafe terrain read during worldgen"))
                && string.contains("yungsbridges:bridge_list")) {
            ci.cancel();
        }
    }
}
