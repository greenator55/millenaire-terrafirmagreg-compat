package tfcvillages.mixin;

import net.minecraft.world.item.Item;
import org.millenaire.building.BuildingInstance;
import org.millenaire.building.GoodAvailabilityHelper;
import org.millenaire.village.Village;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Millenaire 9.1.1 stops hauling a good to a building once it holds what the residents want for themselves. Where someone who wants 16 logs
 * lives in the town hall, a project that needs 50 could never start. A town hall takes whatever is brought, as those without residents do.
 */
@Mixin(value = GoodAvailabilityHelper.class, remap = false)
public abstract class HaulageMixin {
    @Inject(method = "getSinkRequiredGoods", at = @At("HEAD"), cancellable = true)
    private static void tfcv$townHallTakesAll(BuildingInstance building, Item item, Village village, CallbackInfoReturnable<Integer> cir) {
        if (GoodAvailabilityHelper.isTownhall(village, building)) cir.setReturnValue(0);
    }
}
