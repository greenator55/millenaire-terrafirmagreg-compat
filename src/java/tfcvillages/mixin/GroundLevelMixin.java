package tfcvillages.mixin;

import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.millenaire.building.BuildingPlan;
import org.millenaire.building.TemplateLoader;
import org.millenaire.content.ContentFs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Earthworks;

@Mixin(value = TemplateLoader.class, remap = false)
public abstract class GroundLevelMixin {
    @Inject(method = "load", at = @At("HEAD"))
    private static void tfcv$ground(BuildingPlan plan, ServerLevel level, ContentFs fs, CallbackInfoReturnable<Optional<StructureTemplate>> cir) {
        Earthworks.begin(plan, fs);
    }

    @Inject(method = "load", at = @At("RETURN"))
    private static void tfcv$done(BuildingPlan plan, ServerLevel level, ContentFs fs, CallbackInfoReturnable<Optional<StructureTemplate>> cir) {
        Earthworks.end();
    }
}
