package tfcvillages.mixin;

import net.minecraft.server.MinecraftServer;
import org.millenaire.port1201.ChunkLoadTasks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Millenaire for 1.20.1 puts off its work on a newly loaded chunk until the chunk can often no longer be read, so no village site was ever judged around a
 *  travelling player. This does what its 1.21.1 version does: the work runs at once, while the game still shows the chunk that is being loaded. */
@Mixin(value = ChunkLoadTasks.class, remap = false)
public abstract class ChunkTimingMixin {
    @Inject(method = "queue", at = @At("HEAD"), cancellable = true)
    private static void tfcv$atOnce(MinecraftServer server, Runnable task, CallbackInfo ci) { server.execute(task); ci.cancel(); }
}
