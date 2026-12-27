package tfcvillages.mixin;

import java.util.List;
import org.millenaire.building.BuildingPlan;
import org.millenaire.building.SpecialPoint;
import org.millenaire.world.BuildingPlacer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import tfcvillages.Earthworks;

@Mixin(value = BuildingPlacer.class, remap = false)
public abstract class KeptGroundMixin {
    @Redirect(method = {"placePreserveGround", "compilePreserveGroundSteps"}, at = @At(value = "INVOKE", target = "Lorg/millenaire/building/BuildingPlan;specialPoints()Ljava/util/List;"))
    private static List<SpecialPoint> tfcv$groundThatStays(BuildingPlan plan) {
        return Earthworks.points(plan);
    }
}
