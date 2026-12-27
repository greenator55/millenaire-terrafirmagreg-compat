package tfcvillages.mixin;

import java.util.ArrayList;
import java.util.List;
import net.dries007.tfc.common.entities.livestock.WoolyAnimal;
import net.minecraft.core.BlockPos;
import org.millenaire.building.BuildingInstance;
import org.millenaire.goal.GoalContext;
import org.millenaire.goal.gathering.GatheringTarget;
import org.millenaire.goal.gathering.GatheringType;
import org.millenaire.goal.gathering.handler.AbstractGatheringHandler;
import org.millenaire.goal.gathering.handler.ShearingHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Livestock;

@Mixin(value = ShearingHandler.class, remap = false)
public abstract class ShearingMixin extends AbstractGatheringHandler {
    @Unique
    private List<WoolyAnimal> tfcv$ready(GoalContext ctx, GatheringType type) {
        List<WoolyAnimal> out = new ArrayList<>();
        String tag = this.getBuildingTag(type);
        if (tag != null) for (BuildingInstance farm : this.findBuildingsWithTag(ctx.village(), tag)) {
            out.addAll(ctx.level().getEntitiesOfClass(WoolyAnimal.class, scanBoxAround(farm.getFootprintCentre(), 30, 10), Livestock::shearable));
        }
        return out;
    }

    @Inject(method = "canStart", at = @At("HEAD"), cancellable = true)
    private void tfcv$canStart(GoalContext ctx, GatheringType type, CallbackInfoReturnable<Boolean> cir) {
        if (!this.tfcv$ready(ctx, type).isEmpty()) cir.setReturnValue(true);
    }

    @Inject(method = "findTarget", at = @At("HEAD"), cancellable = true)
    private void tfcv$findTarget(GoalContext ctx, GatheringType type, GatheringTarget last, CallbackInfoReturnable<GatheringTarget> cir) {
        BlockPos from = last != null ? last.navigationPos() : ctx.villager().blockPosition();
        WoolyAnimal sheep = findClosestEntity(this.tfcv$ready(ctx, type), from, last, type.batchRadius());
        if (sheep != null) cir.setReturnValue(new GatheringTarget.EntityTarget(sheep));
    }

    @Inject(method = "isTargetStillValid", at = @At("HEAD"), cancellable = true)
    private void tfcv$valid(GoalContext ctx, GatheringType type, GatheringTarget target, CallbackInfoReturnable<Boolean> cir) {
        if (target instanceof GatheringTarget.EntityTarget t && t.entity() instanceof WoolyAnimal sheep) cir.setReturnValue(Livestock.shearable(sheep));
    }

    @Inject(method = "performAction", at = @At("HEAD"), cancellable = true)
    private void tfcv$shear(GoalContext ctx, GatheringType type, GatheringTarget target, CallbackInfoReturnable<Boolean> cir) {
        if (!(target instanceof GatheringTarget.EntityTarget t) || !(t.entity() instanceof WoolyAnimal sheep)) return;
        if (Livestock.shearable(sheep)) Livestock.shear(sheep, ctx.villager().getInventory());
        cir.setReturnValue(true);
    }
}
