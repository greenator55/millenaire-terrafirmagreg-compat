package tfcvillages.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import org.millenaire.block.BlockGrapeVine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Bridge;

@Mixin(value = BlockGrapeVine.class, remap = false)
public abstract class VineSoilMixin {
    @Inject(method = "m_7898_", at = @At("RETURN"), cancellable = true)
    private void tfcv$farmland(BlockState state, LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && state.getValue(BlockGrapeVine.HALF) == Half.BOTTOM && Bridge.is(level.getBlockState(pos.below()), Blocks.FARMLAND)) cir.setReturnValue(true);
    }
}
