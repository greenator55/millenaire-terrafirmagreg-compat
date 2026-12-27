package tfcvillages.mixin;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.millenaire.item.BrickMouldItem;
import org.millenaire.item.UluItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import tfcvillages.Bridge;

/** The player's brick mould and ulu take TFC earth and sand. */
@Mixin(value = {BrickMouldItem.class, UluItem.class}, remap = false)
public abstract class HandToolsMixin {
    @Redirect(method = {"countItem", "removeItem"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;m_150930_(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean tfcv$anySoil(ItemStack stack, Item item) {
        return Bridge.stackIs(stack, item);
    }
}
