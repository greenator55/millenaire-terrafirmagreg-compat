package tfcvillages.mixin;

import java.util.List;
import net.minecraft.core.BlockPos;
import org.millenaire.goal.GoalContext;
import org.millenaire.goal.gathering.GatheringType;
import org.millenaire.goal.gathering.handler.AbstractGatheringHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = AbstractGatheringHandler.class, remap = false)
public interface GatheringAccess {
    @Invoker("collectSoilPositions")
    List<BlockPos> tfcv$soils(GoalContext ctx, GatheringType type);
}
