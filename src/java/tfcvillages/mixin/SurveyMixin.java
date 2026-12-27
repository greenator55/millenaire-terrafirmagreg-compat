package tfcvillages.mixin;

import it.unimi.dsi.fastutil.longs.Long2LongLinkedOpenHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.millenaire.village.VillageManager;
import org.millenaire.village.VillageSavedData;
import org.millenaire.world.SiteHunter;
import org.millenaire.world.VillageSpawnQueue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Millenaire measures the land of a chunk once, just after it loads, and gives up for good if the chunk cannot be read yet. That is what happens to most
 *  chunks around a travelling player, and a village site needs all its chunks measured, so none ever appeared. Such chunks are now measured a little later. */
@Mixin(value = SiteHunter.class, remap = false)
public abstract class SurveyMixin {
    @Unique private static final int TFCV$PER_TICK = 12, TFCV$LOOKS = 256, TFCV$GIVE_UP = 2400;
    @Unique private final Long2LongLinkedOpenHashMap tfcv$late = new Long2LongLinkedOpenHashMap();

    @Shadow public abstract void onChunkLoad(ServerLevel level, ChunkPos pos);

    @Inject(method = "onChunkLoad", at = @At("HEAD"))
    private void tfcv$remember(ServerLevel level, ChunkPos pos, CallbackInfo ci) {
        if (level.getChunkSource().getChunkNow(pos.x, pos.z) == null) tfcv$late.putAndMoveToLast(pos.toLong(), level.getGameTime());
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void tfcv$measureLate(ServerLevel level, VillageSpawnQueue queue, VillageManager manager, VillageSavedData saved, boolean lone, CallbackInfo ci) {
        long now = level.getGameTime(); int looks = Math.min(TFCV$LOOKS, tfcv$late.size()), done = 0;
        for (int i = 0; i < looks && done < TFCV$PER_TICK; i++) {
            long key = tfcv$late.firstLongKey(), since = tfcv$late.removeFirstLong(); ChunkPos pos = new ChunkPos(key);
            if (level.getChunkSource().getChunkNow(pos.x, pos.z) != null) { onChunkLoad(level, pos); done++; }
            else if (now - since < TFCV$GIVE_UP) tfcv$late.putAndMoveToLast(key, since);
        }
    }

    @Inject(method = "reset", at = @At("HEAD"))
    private void tfcv$forget(CallbackInfo ci) { tfcv$late.clear(); }
}
