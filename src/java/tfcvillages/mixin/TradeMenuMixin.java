package tfcvillages.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.millenaire.building.BuildingInstance;
import org.millenaire.building.BuildingInventory;
import org.millenaire.commerce.ShopProfile;
import org.millenaire.commerce.TradeGood;
import org.millenaire.commerce.TradeMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Bridge;
import tfcvillages.Harvests;

/** Food keeps its age when it is bought or sold. */
@Mixin(value = TradeMenu.class, remap = false)
public abstract class TradeMenuMixin {
    @Shadow
    @Final
    private BuildingInstance building;

    @Inject(method = {"executeBuy", "executeSell"}, at = @At("HEAD"))
    private void tfcv$begin(Player player, TradeGood good, int qty, CallbackInfo ci) {
        Bridge.beginTrade();
        Harvests.exact(true);
    }

    @Inject(method = {"executeBuy", "executeSell"}, at = @At("RETURN"))
    private void tfcv$end(Player player, TradeGood good, int qty, CallbackInfo ci) {
        Bridge.endTrade();
        Harvests.exact(false);
    }

    @Redirect(method = "removeMatchingItemsPerType", at = @At(value = "INVOKE", target = "Ljava/util/function/Predicate;test(Ljava/lang/Object;)Z"))
    private static boolean tfcv$noteAge(Predicate<Object> matches, Object stack) {
        boolean ok = matches.test(stack);
        if (ok) Bridge.noteFood((ItemStack) stack);
        return ok;
    }

    @ModifyArg(method = "giveItems", at = @At(value = "INVOKE", target = "Lorg/millenaire/item/PlayerInventoryHelper;giveOrDrop(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V"), index = 1)
    private ItemStack tfcv$keepAge(ItemStack stack) {
        return Bridge.dated(stack);
    }

    /** Each grain and bread is listed and counted as itself. */
    @Inject(method = {"countStockForGood", "buildClientEntries"}, at = @At("HEAD"))
    private void tfcv$countExactly(CallbackInfoReturnable<?> cir) {
        Harvests.exact(true);
    }

    @Inject(method = {"countStockForGood", "buildClientEntries"}, at = @At("RETURN"))
    private void tfcv$countedExactly(CallbackInfoReturnable<?> cir) {
        Harvests.exact(false);
    }

    /** Leaves out grains and breads that neither side has, so shops are not cluttered with them. */
    @Inject(method = "resolveGoods", at = @At("RETURN"), cancellable = true)
    private void tfcv$onlyWhatThereIs(ShopProfile profile, List<TradeGood> catalog, Inventory inventory, CallbackInfoReturnable<List<TradeGood>> cir) {
        BuildingInventory store = this.building == null ? null : this.building.getInventory();
        List<TradeGood> out = new ArrayList<>();
        for (TradeGood good : cir.getReturnValue()) {
            boolean show = !Harvests.isVariant(good.id());
            if (!show) {
                Harvests.exact(true);
                try {
                    show = store != null && good.resolveItem() != null && store.getCount(inventory.player.level(), good.resolveItem()) > 0;
                } finally {
                    Harvests.exact(false);
                }
                for (int i = 0; !show && i < inventory.getContainerSize(); i++) show = good.matchesItem(inventory.getItem(i));
            }
            if (show) out.add(good);
        }
        cir.setReturnValue(out);
    }
}
