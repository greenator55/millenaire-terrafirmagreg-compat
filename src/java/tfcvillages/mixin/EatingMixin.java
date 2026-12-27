package tfcvillages.mixin;

import net.dries007.tfc.common.capabilities.food.FoodCapability;
import net.dries007.tfc.common.capabilities.food.IFood;
import net.dries007.tfc.common.capabilities.food.TFCFoodData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.millenaire.item.MillFoodItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Village food fills TFC's hunger, thirst and nutrition. TFC ignores the call Millenaire normally makes. */
@Mixin(value = MillFoodItem.class, remap = false)
public abstract class EatingMixin {
    @Inject(method = "m_5922_", at = @At("HEAD"))
    private void tfcv$eat(ItemStack stack, Level level, LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
        if (level.isClientSide() || !(entity instanceof Player player) || !(player.getFoodData() instanceof TFCFoodData hunger)) return;
        IFood food = FoodCapability.get(stack);
        if (food != null) hunger.eat(food);
    }
}
