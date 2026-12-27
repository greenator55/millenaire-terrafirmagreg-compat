package tfcvillages.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.millenaire.block.BlockGrapeVine;
import org.millenaire.block.BlockMillCrops;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Bridge;

/** Millenaire's own crops grow on TFC farmland. */
@Mixin(value = {BlockMillCrops.class, BlockGrapeVine.class}, remap = false)
public abstract class CropSoilMixin {
    @Inject(method = "m_6266_", at = @At("RETURN"), cancellable = true)
    private void tfcv$farmland(BlockState soil, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && Bridge.is(soil, Blocks.FARMLAND)) cir.setReturnValue(true);
    }
}
