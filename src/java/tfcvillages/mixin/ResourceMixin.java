package tfcvillages.mixin;

import java.io.IOException;
import java.io.InputStream;
import org.millenaire.content.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.JsonTranslate;

@Mixin(value = {Resource.ClasspathResource.class, Resource.FileResource.class}, remap = false)
public abstract class ResourceMixin {
    @Inject(method = "open", at = @At("RETURN"), cancellable = true)
    private void tfcv$translate(CallbackInfoReturnable<InputStream> cir) throws IOException {
        cir.setReturnValue(JsonTranslate.translate(((Resource) (Object) this).relPath(), cir.getReturnValue()));
    }
}
