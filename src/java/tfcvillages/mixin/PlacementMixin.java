package tfcvillages.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.millenaire.world.BuildingPlacer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Bridge;

@Mixin(value = BuildingPlacer.class, remap = false)
public abstract class PlacementMixin {
    @Inject(method = "applyFacingGuess(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;ZZZ)Lnet/minecraft/world/level/block/state/BlockState;",
        at = @At("RETURN"), cancellable = true)
    private static void tfcv$translate(Level level, BlockPos pos, BlockState state, boolean chest, boolean torch, boolean furnace, CallbackInfoReturnable<BlockState> cir) {
        cir.setReturnValue(Bridge.toWorld(level, pos, cir.getReturnValue()));
    }
}
