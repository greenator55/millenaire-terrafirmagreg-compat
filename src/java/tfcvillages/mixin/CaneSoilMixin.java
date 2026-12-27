package tfcvillages.mixin;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.millenaire.block.mock.CropType;
import org.millenaire.block.mock.MockSoilBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** TFC's sugar cane is a field crop, so its plots are earth instead of sand. */
@Mixin(value = MockSoilBlock.class, remap = false)
public abstract class CaneSoilMixin {
    @Inject(method = "replacementFor", at = @At("RETURN"), cancellable = true)
    private static void tfcv$earth(CropType crop, CallbackInfoReturnable<BlockState> cir) {
        if (crop == CropType.SUGAR_CANE) cir.setReturnValue(Blocks.DIRT.defaultBlockState());
    }
}
