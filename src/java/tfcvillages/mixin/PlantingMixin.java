package tfcvillages.mixin;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.Block;
import org.millenaire.goal.GoalContext;
import org.millenaire.goal.gathering.GatheringTarget;
import org.millenaire.goal.gathering.GatheringType;
import org.millenaire.goal.gathering.handler.PlantingHandler;
import org.millenaire.item.BlockHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Farming;

@Mixin(value = PlantingHandler.class, remap = false)
public abstract class PlantingMixin {
    @Redirect(method = "findPlantableBlock", at = @At(value = "INVOKE", target = "Lorg/millenaire/goal/gathering/handler/PlantingHandler;collectSoilPositions(Lorg/millenaire/goal/GoalContext;Lorg/millenaire/goal/gathering/GatheringType;)Ljava/util/List;"))
    private List<BlockPos> tfcv$sowInSeason(PlantingHandler self, GoalContext ctx, GatheringType type) {
        List<BlockPos> soils = ((GatheringAccess) self).tfcv$soils(ctx, type);
        String crop = GsonHelper.getAsString(type.handlerParams(), "cropBlock", null);
        return crop == null ? soils : Farming.sowable(ctx.level(), BlockHelper.resolve(crop), soils);
    }

    @Unique
    private GoalContext tfcv$ctx;
    @Unique
    private BlockPos tfcv$soil;

    /** Sows whichever crop of the family suits this spot. */
    @Redirect(method = "performAction", at = @At(value = "INVOKE", target = "Lorg/millenaire/item/BlockHelper;resolve(Ljava/lang/String;)Lnet/minecraft/world/level/block/Block;"))
    private Block tfcv$suited(String id) {
        Block crop = BlockHelper.resolve(id);
        return crop == null || this.tfcv$soil == null ? crop : Farming.choose(this.tfcv$ctx.level(), crop, this.tfcv$soil);
    }

    /** A dead crop still holds seed. The farmer picks it up before sowing again. */
    @Inject(method = "performAction", at = @At("HEAD"))
    private void tfcv$saveSeed(GoalContext ctx, GatheringType type, GatheringTarget target, CallbackInfoReturnable<Boolean> cir) {
        if (!(target instanceof GatheringTarget.BlockTarget block)) return;
        this.tfcv$ctx = ctx;
        this.tfcv$soil = block.pos();
        ServerLevel level = ctx.level();
        BlockPos above = block.pos().above();
        if (level.getBlockState(above).getBlock() instanceof net.dries007.tfc.common.blocks.crop.DeadCropBlock) {
            Farming.collect(ctx.villager().getInventory(), Farming.harvest(level, above));
        }
    }

    @Inject(method = "performAction", at = @At("RETURN"))
    private void tfcv$compost(GoalContext ctx, GatheringType type, GatheringTarget target, CallbackInfoReturnable<Boolean> cir) {
        if (target instanceof GatheringTarget.BlockTarget block) Farming.compost(ctx.level(), block.pos());
    }
}
