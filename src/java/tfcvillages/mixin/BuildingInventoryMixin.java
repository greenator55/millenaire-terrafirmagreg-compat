package tfcvillages.mixin;

import java.util.List;
import java.util.Map;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.millenaire.building.BuildingInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Bridge;
import tfcvillages.Harvests;

@Mixin(value = BuildingInventory.class, remap = false)
public abstract class BuildingInventoryMixin {
    @Shadow
    private List<Container> resolveContainers(Level level) {
        throw new AssertionError();
    }

    /** Villagers throw away food that has gone off. */
    @Inject(method = "scanChests", at = @At("HEAD"))
    private void tfcv$discardRotten(Level level, CallbackInfoReturnable<Map<Item, Integer>> cir) {
        if (level.isClientSide()) return;
        for (Container c : this.resolveContainers(level)) {
            for (int i = 0; i < c.getContainerSize(); i++) if (Bridge.isRotten(c.getItem(i))) c.setItem(i, ItemStack.EMPTY);
        }
    }

    @Redirect(method = "scanChests", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;m_41720_()Lnet/minecraft/world/item/Item;"))
    private Item tfcv$countFamily(ItemStack stack) {
        return Bridge.item(stack.getItem());
    }

    @ModifyVariable(method = {"getCount", "add", "remove"}, at = @At("HEAD"), argsOnly = true)
    private Item tfcv$family(Item item) {
        return Bridge.item(item);
    }

    @Redirect(method = "remove", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;m_150930_(Lnet/minecraft/world/item/Item;)Z"))
    private boolean tfcv$removeFamily(ItemStack stack, Item item) {
        return Bridge.stackIs(stack, item);
    }

    @Redirect(method = "removeFromContainer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;m_150930_(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean tfcv$takeFamily(ItemStack stack, Item item) {
        boolean ok = Bridge.stackIs(stack, item);
        if (ok) Bridge.noteFood(stack);
        return ok;
    }

    @Redirect(method = "addToContainer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;m_150930_(Lnet/minecraft/world/item/Item;)Z"))
    private static boolean tfcv$sameFamily(ItemStack stack, Item item) {
        return Bridge.stackIs(stack, item);
    }

    @ModifyArg(method = "addToContainer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/Container;m_6836_(ILnet/minecraft/world/item/ItemStack;)V"), index = 1)
    private static ItemStack tfcv$keepAge(ItemStack stack) {
        return Bridge.dated(stack);
    }

    /** Fresh food added to an older pile leaves the pile at an age in between. */
    @Redirect(method = "addToContainer", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;m_41769_(I)V"))
    private static void tfcv$mixAges(ItemStack stack, int count) {
        Bridge.pile(stack, count);
    }

    @Shadow
    public abstract int getCount(Level level, Item item);

    @Shadow
    public abstract int add(Level level, Item item, int count);

    @Shadow
    public abstract int remove(Level level, Item item, int count);

    @Inject(method = "getCount", at = @At("HEAD"), cancellable = true)
    private void tfcv$countAny(Level level, Item item, CallbackInfoReturnable<Integer> cir) {
        List<Item> family = Harvests.family(Bridge.item(item));
        if (family == null) return;
        Harvests.exact(true);
        try {
            int n = 0;
            for (Item member : family) n += this.getCount(level, member);
            cir.setReturnValue(n);
        } finally {
            Harvests.exact(false);
        }
    }

    @Inject(method = "remove", at = @At("HEAD"), cancellable = true)
    private void tfcv$takeAny(Level level, Item item, int count, CallbackInfoReturnable<Integer> cir) {
        Item head = Bridge.item(item);
        List<Item> family = Harvests.family(head);
        if (family == null) return;
        Harvests.exact(true);
        try {
            int left = count;
            for (Item member : family) {
                if (left <= 0) break;
                int n = this.remove(level, member, left);
                Harvests.took(head, member, n);
                left -= n;
            }
            cir.setReturnValue(count - Math.max(left, 0));
        } finally {
            Harvests.exact(false);
        }
    }

    @Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private void tfcv$storeAsItIs(Level level, Item item, int count, CallbackInfoReturnable<Integer> cir) {
        Item head = Bridge.item(item);
        if (count <= 0 || Harvests.family(head) == null) return;
        Map<Item, Integer> parts = Harvests.deliver(head, count);
        Harvests.exact(true);
        try {
            int n = 0;
            for (Map.Entry<Item, Integer> part : parts.entrySet()) n += this.add(level, part.getKey(), part.getValue());
            cir.setReturnValue(n);
        } finally {
            Harvests.exact(false);
        }
    }
}
