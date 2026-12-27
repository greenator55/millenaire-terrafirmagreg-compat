package tfcvillages.mixin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import org.millenaire.goal.GoalRegistry;
import org.millenaire.goal.gathering.GatheringGoal;
import org.millenaire.goal.gathering.GatheringType;
import org.millenaire.goal.gathering.GatheringTypeLoader;
import org.millenaire.goal.gathering.GatheringHandlerRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the jobs that come with this add-on. A job of the same name in a content pack goes first. */
@Mixin(value = GatheringTypeLoader.class, remap = false)
public abstract class OwnJobsMixin {
    @Shadow
    private static GatheringType parseGatheringType(String filename, JsonObject json) {
        throw new AssertionError();
    }

    @Inject(method = "loadExternal", at = @At("RETURN"))
    private static void tfcv$ownJobs(GoalRegistry registry, CallbackInfo ci) {
        for (JsonElement name : tfcv$read("jobs.json").getAsJsonArray()) {
            String id = name.getAsString();
            GatheringType type = parseGatheringType(id, tfcv$read("gathering/" + id + ".json").getAsJsonObject());
            if (registry.get(type.id()) instanceof GatheringGoal) continue;
            registry.replace(new GatheringGoal(type, GatheringHandlerRegistry.get(type.handlerId())));
        }
    }

    private static JsonElement tfcv$read(String file) {
        try (InputStream in = tfcvillages.Cottage.class.getResourceAsStream("/tfcvillages/" + file)) {
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
