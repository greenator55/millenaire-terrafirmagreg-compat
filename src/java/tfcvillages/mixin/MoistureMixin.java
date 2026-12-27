package tfcvillages.mixin;

import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.millenaire.building.placement.BlockPlacementEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** TFC farmland gets its moisture from rainfall and nearby water, so there is nothing to set. */
@Mixin(value = BlockPlacementEngine.class, remap = false)
public abstract class MoistureMixin {
    @Inject(method = "hydrateIfFarmland", at = @At("HEAD"), cancellable = true)
    private static void tfcv$skip(BlockState state, CallbackInfoReturnable<BlockState> cir) {
        if (!state.hasProperty(FarmBlock.MOISTURE)) cir.setReturnValue(state);
    }
}
