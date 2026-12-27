package tfcvillages.mixin;

import net.dries007.tfc.common.entities.livestock.TFCAnimalProperties;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.millenaire.goal.gathering.handler.BreedingHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Livestock;

@Mixin(value = BreedingHandler.class, remap = false)
public abstract class BreedingMixin {
    @Inject(method = "isBreedingCandidate", at = @At("HEAD"), cancellable = true)
    private static void tfcv$hungry(Animal animal, CallbackInfoReturnable<Boolean> cir) {
        if (animal instanceof TFCAnimalProperties) cir.setReturnValue(Livestock.wantsFeeding(animal));
    }

    @Redirect(method = "selectBreedable", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Animal;m_6898_(Lnet/minecraft/world/item/ItemStack;)Z"))
    private static boolean tfcv$couldEat(Animal animal, ItemStack stack) {
        return Livestock.eats(animal, stack);
    }

    @Redirect(method = "performAction", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Animal;m_6898_(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean tfcv$eats(Animal animal, ItemStack stack) {
        return Livestock.eats(animal, stack);
    }

    @Redirect(method = "performAction", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Animal;m_27595_(Lnet/minecraft/world/entity/player/Player;)V"))
    private void tfcv$feed(Animal animal, Player player) {
        Livestock.feed(animal);
    }
}
