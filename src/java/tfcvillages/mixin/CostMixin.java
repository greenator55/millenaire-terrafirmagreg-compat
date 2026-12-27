package tfcvillages.mixin;

import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.millenaire.building.BuildingCostCalculator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Bridge;

@Mixin(value = BuildingCostCalculator.class, remap = false)
public abstract class CostMixin {
    @Inject(method = "computeCost", at = @At("RETURN"), cancellable = true)
    private static void tfcv$cost(CompoundTag nbt, CallbackInfoReturnable<Map<ResourceLocation, Integer>> cir) {
        cir.setReturnValue(Bridge.cost(cir.getReturnValue()));
    }
}
