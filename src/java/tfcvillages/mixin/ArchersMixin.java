package tfcvillages.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.millenaire.entity.MillVillager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** An archer stops to shoot at anyone 5 to 20 blocks away, also through a wall, so a raid could stand still for many minutes. One who sees nobody now walks closer. */
@Mixin(targets = "org.millenaire.goal.impl.CombatGoalSupport", remap = false)
public abstract class ArchersMixin {
    @Shadow static boolean shouldHoldAndFire(MillVillager v, double distSq) { throw new AssertionError(); }

    @Redirect(method = "pursueAndAttack", at = @At(value = "INVOKE", target = "Lorg/millenaire/goal/impl/CombatGoalSupport;shouldHoldAndFire(Lorg/millenaire/entity/MillVillager;D)Z"))
    private static boolean tfcv$onlyInSight(MillVillager v, double distSq, MillVillager self, LivingEntity target, double speed, double range) {
        return shouldHoldAndFire(v, distSq) && v.hasLineOfSight(target);
    }
}
