package tfcvillages.mixin;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import org.millenaire.goal.gathering.handler.ChoppingHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Farming;

@Mixin(value = ChoppingHandler.class, remap = false)
public abstract class LeavesMixin {
    @Inject(method = "resolveSaplingFromLeaf", at = @At("HEAD"), cancellable = true)
    private void tfcv$sapling(BlockState leaves, CallbackInfoReturnable<Item> cir) {
        Item sapling = Farming.saplingFor(leaves);
        if (sapling != null) cir.setReturnValue(sapling);
    }
}
