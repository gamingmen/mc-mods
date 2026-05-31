package fbanna.chestprotection.mixin;

import eu.pb4.sgui.api.gui.SimpleGui;
import fbanna.chestprotection.ChestProtection;
import fbanna.chestprotection.check.CheckChest;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

@Mixin(Containers.class)
public class MixinBreak {

    @Inject(method = "dropContents(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/Container;)V", at = @At("TAIL"))
    private static void inject(Level world, BlockPos pos, Container container, CallbackInfo ci){
        for(int i = ChestProtection.SHOPS.size()-1; i >= 0; i--) {
            CheckChest shop = ChestProtection.SHOPS.get(i);
            Optional<CheckChest> potentialChest = shop.checkSame(pos, world);

            if (potentialChest.isPresent()) {
                CheckChest chest = potentialChest.get();
                Optional<SimpleGui> optionalScreen = chest.getScreen();

                if (optionalScreen.isPresent()) {
                    SimpleGui screen = optionalScreen.get();
                    screen.close();
                }

                return;
            }
        }
    }
}
