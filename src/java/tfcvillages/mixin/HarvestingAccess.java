package tfcvillages.mixin;

import java.util.function.Predicate;
import net.minecraft.world.level.block.state.BlockState;
import org.millenaire.goal.gathering.GatheringType;
import org.millenaire.goal.gathering.handler.HarvestingHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = HarvestingHandler.class, remap = false)
public interface HarvestingAccess {
    @Invoker("getCachedPredicate")
    Predicate<BlockState> tfcv$ripe(GatheringType type);
}
