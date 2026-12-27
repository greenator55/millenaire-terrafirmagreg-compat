package tfcvillages.mixin;

import org.millenaire.config.MillenaireServerConfig;
import org.millenaire.config.NavDriverType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Villages were tested with Millenaire's other way of walking, so that is the default here. The setting "navDriver" still decides. */
@Mixin(value = MillenaireServerConfig.class, remap = false)
public abstract class SettingsMixin {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/common/ForgeConfigSpec$Builder;defineEnum(Ljava/lang/String;Ljava/lang/Enum;)Lnet/minecraftforge/common/ForgeConfigSpec$EnumValue;"), index = 1)
    private Enum<?> tfcv$walkLocally(Enum<?> normal) {
        return NavDriverType.LOCAL_RECOVERY;
    }
}
