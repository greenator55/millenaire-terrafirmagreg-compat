package tfcvillages.mixin;

import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Item;
import org.millenaire.entity.VillagerInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Bridge;
import tfcvillages.Harvests;

@Mixin(value = VillagerInventory.class, remap = false)
public abstract class VillagerInventoryMixin {
    @Shadow
    public abstract int getCount(Item item);

    @Shadow
    public abstract void add(Item item, int count);

    @Shadow
    public abstract int remove(Item item, int count);

    @ModifyVariable(method = {"add", "remove", "getCount"}, at = @At("HEAD"), argsOnly = true)
    private Item tfcv$family(Item item) {
        return Bridge.item(item);
    }

    @Inject(method = "getCount", at = @At("HEAD"), cancellable = true)
    private void tfcv$countAny(Item item, CallbackInfoReturnable<Integer> cir) {
        List<Item> family = Harvests.family(Bridge.item(item));
        if (family == null) return;
        Harvests.exact(true);
        try {
            int n = 0;
            Map<Item, Integer> members = new java.util.LinkedHashMap<>();
            for (Item member : family) {
                int has = this.getCount(member);
                if (has > 0) members.put(member, has);
                n += has;
            }
            Harvests.carrying(Bridge.item(item), members);
            cir.setReturnValue(n);
        } finally {
            Harvests.exact(false);
        }
    }

    @Inject(method = "remove", at = @At("HEAD"), cancellable = true)
    private void tfcv$takeAny(Item item, int count, CallbackInfoReturnable<Integer> cir) {
        Item head = Bridge.item(item);
        List<Item> family = Harvests.family(head);
        if (family == null) return;
        Harvests.exact(true);
        try {
            int left = count;
            for (Item member : family) {
                if (left <= 0) break;
                int n = this.remove(member, left);
                Harvests.handedOver(head, member, n);
                left -= n;
            }
            cir.setReturnValue(count - Math.max(left, 0));
        } finally {
            Harvests.exact(false);
        }
    }

    @Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private void tfcv$carryAsItIs(Item item, int count, CallbackInfo ci) {
        Item head = Bridge.item(item);
        if (count <= 0 || Harvests.family(head) == null) return;
        Map<Item, Integer> parts = Harvests.put(head, count);
        Harvests.exact(true);
        try {
            parts.forEach(this::add);
        } finally {
            Harvests.exact(false);
        }
        ci.cancel();
    }
}
