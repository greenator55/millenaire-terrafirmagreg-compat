package tfcvillages.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.millenaire.goal.gathering.handler.SlaughterHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import tfcvillages.Livestock;

@Mixin(value = SlaughterHandler.class, remap = false)
public abstract class SlaughterMixin {
    @Redirect(method = "performAction", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean tfcv$blow(Mob mob, DamageSource source, float damage) {
        return mob.hurt(source, Livestock.blow(damage, mob));
    }

    /** Never the last male or the last female. */
    @Redirect(method = "findTarget", at = @At(value = "INVOKE", target = "Ljava/util/List;addAll(Ljava/util/Collection;)Z"))
    private boolean tfcv$surplusOnly(java.util.List<Mob> list, java.util.Collection<? extends Mob> adults) {
        return list.addAll(Livestock.surplus(adults));
    }

    @Redirect(method = "pickupNearbyItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;m_41720_()Lnet/minecraft/world/item/Item;"))
    private Item tfcv$butcher(ItemStack stack) {
        return Livestock.butcher(stack.getItem());
    }
}
