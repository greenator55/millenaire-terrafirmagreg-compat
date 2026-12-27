package tfcvillages.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import org.millenaire.building.BuildingInstance;
import org.millenaire.village.Village;
import org.millenaire.village.VillageEnvironmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Livestock;

@Mixin(value = VillageEnvironmentHelper.class, remap = false)
public abstract class PensMixin {
    @Inject(method = "resolveAnimalType", at = @At("RETURN"), cancellable = true)
    private static void tfcv$livestock(String type, CallbackInfoReturnable<EntityType<?>> cir) {
        cir.setReturnValue(Livestock.type(cir.getReturnValue()));
    }

    @Redirect(method = "updatePens", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;m_7967_(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean tfcv$tame(ServerLevel level, Entity animal) {
        return Livestock.joinHerd(level, animal);
    }

    @Redirect(method = "updatePens", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;m_6443_(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private static java.util.List<net.minecraft.world.entity.animal.Animal> tfcv$standingHerd(ServerLevel level, Class<net.minecraft.world.entity.animal.Animal> kind, net.minecraft.world.phys.AABB pen, java.util.function.Predicate<net.minecraft.world.entity.animal.Animal> which) {
        Livestock.gather(level, kind, pen, which);
        return Livestock.standing(level.getEntitiesOfClass(kind, pen, which));
    }

    @Inject(method = "updatePens", at = @At("HEAD"))
    private static void tfcv$eggs(ServerLevel level, Village village, boolean completeRespawn, CallbackInfo ci) {
        for (BuildingInstance b : village.getBuildings()) {
            if (b.isOperational() && !b.getPointsByType("animalSpawn").isEmpty()) Livestock.layEggs(level, b.getFootprintCentre());
        }
    }
}
