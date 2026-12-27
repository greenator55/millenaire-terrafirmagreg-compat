package tfcvillages.mixin;

import org.millenaire.goal.GoalContext;
import org.millenaire.goal.gathering.GatheringGoal;
import org.millenaire.goal.gathering.GatheringType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Cottage;

/** A cottage job is only worth doing while a building project is short of the very thing it makes. */
@Mixin(value = GatheringGoal.class, remap = false)
public abstract class CottageMixin {
    @Shadow
    public abstract GatheringType getGatheringType();

    @Inject(method = "canStart", at = @At("HEAD"), cancellable = true)
    private void tfcv$onlyWhenShort(GoalContext ctx, CallbackInfoReturnable<Boolean> cir) {
        GatheringType type = this.getGatheringType();
        if (Cottage.isCottage(type) && !Cottage.worthDoing(ctx, type)) cir.setReturnValue(false);
    }
}
