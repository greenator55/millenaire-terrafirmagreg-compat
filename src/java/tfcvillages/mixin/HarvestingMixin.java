package tfcvillages.mixin;

import java.util.function.Predicate;
import net.dries007.tfc.common.blocks.crop.ICropBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.millenaire.goal.GoalContext;
import org.millenaire.goal.gathering.GatheringTarget;
import org.millenaire.goal.gathering.GatheringType;
import org.millenaire.goal.gathering.handler.HarvestingHandler;
import org.millenaire.item.BlockHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.millenaire.goal.gathering.handler.AbstractGatheringHandler;
import tfcvillages.Farming;

/** TFC decides how much a crop yields. The amounts in Millenaire's job files are only used for its own crops. */
@Mixin(value = HarvestingHandler.class, remap = false)
public abstract class HarvestingMixin extends AbstractGatheringHandler {
    @Inject(method = "performAction", at = @At("HEAD"), cancellable = true)
    private void tfcv$harvest(GoalContext ctx, GatheringType type, GatheringTarget target, CallbackInfoReturnable<Boolean> cir) {
        if (!(target instanceof GatheringTarget.BlockTarget block)) return;
        ServerLevel level = ctx.level();
        BlockPos pos = block.pos();
        if (!(level.getBlockState(pos).getBlock() instanceof ICropBlock)) return;
        if (((HarvestingAccess) this).tfcv$ripe(type).test(level.getBlockState(pos))) {
            Farming.collect(ctx.villager().getInventory(), Farming.harvest(level, pos));
            this.applyIrrigationBonus(ctx, type);
        }
        cir.setReturnValue(true);
    }

    @Inject(method = "buildPredicate", at = @At("RETURN"), cancellable = true)
    private void tfcv$anyOfTheFamily(GatheringType type, CallbackInfoReturnable<Predicate<BlockState>> cir) {
        Block wanted = BlockHelper.resolve(GsonHelper.getAsString(type.handlerParams(), "targetBlock", null));
        Predicate<BlockState> usual = cir.getReturnValue();
        if (wanted instanceof ICropBlock) cir.setReturnValue(state -> usual.test(state) || Farming.ripeRelative(wanted, state));
    }
}
