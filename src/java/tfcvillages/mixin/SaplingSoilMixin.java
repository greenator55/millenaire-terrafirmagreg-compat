package tfcvillages.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.millenaire.block.AppleTreeSaplingBlock;
import org.millenaire.block.OliveTreeSaplingBlock;
import org.millenaire.block.PistachioTreeSaplingBlock;
import org.spongepowered.asm.mixin.Mixin;
import tfcvillages.Bridge;

/** Millenaire's own orchard trees take root in TFC soil. */
@Mixin(value = {AppleTreeSaplingBlock.class, OliveTreeSaplingBlock.class, PistachioTreeSaplingBlock.class}, remap = false)
public abstract class SaplingSoilMixin extends BushBlock {
    protected SaplingSoilMixin(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean mayPlaceOn(BlockState soil, BlockGetter level, BlockPos pos) {
        return super.mayPlaceOn(soil, level, pos) || Bridge.isSoil(soil);
    }
}
