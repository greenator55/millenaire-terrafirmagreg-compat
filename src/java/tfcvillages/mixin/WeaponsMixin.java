package tfcvillages.mixin;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.millenaire.combat.CombatHelper;
import org.millenaire.entity.MillVillager;
import org.millenaire.entity.VillagerCombat;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import tfcvillages.Weapons;

/** Villagers hit as hard as Millenaire meant them to, whatever their weapon had to be replaced with. */
@Mixin(value = VillagerCombat.class, remap = false)
public abstract class WeaponsMixin {
    @Shadow @Final private MillVillager villager;

    @Redirect(method = "getAttackStrength", at = @At(value = "INVOKE", target = "Lorg/millenaire/combat/CombatHelper;weaponDamage(Lnet/minecraft/world/item/ItemStack;)D"))
    private double tfcv$asMeant(ItemStack held) {
        double full = CombatHelper.weaponDamage(held);
        if (held.isEmpty() || villager.getVillagerTypeId() == null) return full;
        return Weapons.inHand(villager.getVillagerTypeId().getPath(), BuiltInRegistries.ITEM.getKey(held.getItem()).toString(), villager.getInventory().getCount(held.getItem()), full);
    }
}
