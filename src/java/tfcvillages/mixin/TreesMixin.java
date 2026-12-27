package tfcvillages.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.millenaire.goal.gathering.handler.SaplingPlantingHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Bridge;

@Mixin(value = SaplingPlantingHandler.class, remap = false)
public abstract class TreesMixin {
    @Inject(method = "resolveSaplingFromSubtype", at = @At("RETURN"), cancellable = true)
    private static void tfcv$sapling(String subtype, CallbackInfoReturnable<Block> cir) {
        cir.setReturnValue(Bridge.block(cir.getReturnValue()));
    }
}
