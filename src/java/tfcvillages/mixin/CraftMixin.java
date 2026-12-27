package tfcvillages.mixin;

import net.minecraft.core.BlockPos;
import org.millenaire.building.BuildingInstance;
import org.millenaire.goal.GoalContext;
import org.millenaire.goal.gathering.GatheringTarget;
import org.millenaire.goal.gathering.GatheringType;
import org.millenaire.goal.gathering.handler.CraftingHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Harvests;

@Mixin(value = CraftingHandler.class, remap = false)
public abstract class CraftMixin {
    @Inject(method = "performAction", at = @At("HEAD"))
    private void tfcv$begin(GoalContext ctx, GatheringType type, GatheringTarget target, CallbackInfoReturnable<Boolean> cir) {
        Harvests.craft(true);
    }

    @Inject(method = "performAction", at = @At("RETURN"))
    private void tfcv$end(GoalContext ctx, GatheringType type, GatheringTarget target, CallbackInfoReturnable<Boolean> cir) {
        Harvests.craft(false);
    }

    /** Former furnace jobs are done at the furnace when the building has no other work spot. */
    @Inject(method = "getCraftingPos", at = @At("RETURN"), cancellable = true)
    private void tfcv$atTheHearth(BuildingInstance building, CallbackInfoReturnable<BlockPos> cir) {
        if (cir.getReturnValue() != null) return;
        if (!building.getFurnacePositions().isEmpty()) cir.setReturnValue(building.getFurnacePositions().get(0));
        else if (!building.getFirePitPositions().isEmpty()) cir.setReturnValue(building.getFirePitPositions().get(0));
    }
}
