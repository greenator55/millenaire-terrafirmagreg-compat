package tfcvillages.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfcvillages.Bridge;

/** Whole buildings placed at once, as when a village first appears. */
@Mixin(targets = "org.millenaire.world.MockBlockProcessor", remap = false)
public abstract class TemplateMixin {
    @Inject(method = "process", at = @At("RETURN"), cancellable = true)
    private void tfcv$translate(LevelReader level, BlockPos offset, BlockPos pos, StructureBlockInfo original, StructureBlockInfo transformed,
        StructurePlaceSettings settings, StructureTemplate template, CallbackInfoReturnable<StructureBlockInfo> cir) {
        StructureBlockInfo info = cir.getReturnValue();
        if (info == null) return;
        BlockState state = Bridge.toWorld(level, info.pos(), info.state());
        if (state != info.state()) cir.setReturnValue(new StructureBlockInfo(info.pos(), state, null));
    }
}
