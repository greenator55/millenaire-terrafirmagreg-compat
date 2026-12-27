package tfcvillages.mixin;

import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import org.millenaire.building.HearthTemplateSanitizer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Earthworks;

@Mixin(value = HearthTemplateSanitizer.class, remap = false)
public abstract class EarthMixin {
    @Inject(method = "sanitize", at = @At("HEAD"))
    private static void tfcv$shore(CompoundTag nbt, Provider lookup, CallbackInfoReturnable<Boolean> cir) {
        Earthworks.shore(nbt);
    }
}
