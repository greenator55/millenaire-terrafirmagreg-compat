package tfcvillages.mixin;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.millenaire.commerce.TradeGood;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Bridge;

@Mixin(value = TradeGood.class, remap = false)
public abstract class TradeGoodMixin {
    @Inject(method = "matchesItem", at = @At("RETURN"), cancellable = true)
    private void tfcv$match(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        TradeGood self = (TradeGood) (Object) this;
        if (stack.isEmpty()) return;
        if (Bridge.isRotten(stack)) {
            cir.setReturnValue(false);
        } else if (!self.isTag()) {
            Item wanted = self.resolveItem();
            cir.setReturnValue(wanted != null && Bridge.item(stack.getItem()) == Bridge.item(wanted));
        }
    }
}
