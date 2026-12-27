package tfcvillages;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.millenaire.Millenaire;
import org.millenaire.building.BuildingInstance;
import org.millenaire.building.GoodAvailabilityHelper;
import org.millenaire.culture.ModCultures;
import org.millenaire.culture.VillagerType;
import org.millenaire.goal.GoalContext;
import org.millenaire.goal.gathering.GatheringGoal;
import org.millenaire.goal.gathering.GatheringType;
import org.millenaire.village.Village;
import org.millenaire.village.VillagerRecord;

/** Stop-gap work by a household villager, for building materials that nobody in the village makes yet. */
public final class Cottage {
    /** What each ordinary job brings in, by job. */
    private static final Map<GatheringType, Set<String>> MAKES = new ConcurrentHashMap<>();
    /** Since when each village has been short of a thing that someone there makes, and when that was last noticed. */
    private static final Map<Village, Map<String, long[]>> SHORT = Collections.synchronizedMap(new WeakHashMap<>());
    private static final long PATIENCE = 24000;

    private Cottage() {
    }

    public static boolean isCottage(GatheringType type) {
        return type.id().getPath().startsWith("cottage_");
    }

    /** Only while a project is short of the very thing, and only if no one makes it for a living, or the shortage has lasted a day. */
    public static boolean worthDoing(GoalContext ctx, GatheringType type) {
        Village village = ctx.village();
        BuildingInstance hall = village.getTownhall();
        if (hall == null || hall.getInventory() == null || ctx.level() == null) return false;
        String id = type.handlerParams().getAsJsonArray("outputs").get(0).getAsJsonObject().get("item").getAsString();
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(id));
        int wanted = GoodAvailabilityHelper.getConstructionReservedQuantity(item, ctx.level(), village, null);
        if (wanted <= 0 || hall.getInventory().getCount(ctx.level(), item) + ctx.villager().getInventory().getCount(item) >= wanted) return false;
        if (!hasSpecialist(village, id)) return true;
        // someone makes it for a living: give them a day before helping out
        long now = ctx.level().getGameTime();
        Map<String, long[]> since = SHORT.computeIfAbsent(village, v -> new ConcurrentHashMap<>());
        long[] seen = since.computeIfAbsent(id, i -> new long[]{now, now});
        if (now - seen[1] > PATIENCE / 2) seen[0] = now; // that shortage was over in the meantime
        seen[1] = now;
        return now - seen[0] >= PATIENCE;
    }

    private static boolean hasSpecialist(Village village, String item) {
        Set<ResourceLocation> seen = new HashSet<>();
        for (VillagerRecord v : village.getVillagerRecords().values()) {
            if (!seen.add(v.getVillagerTypeId())) continue;
            VillagerType type = ModCultures.getVillagerType(v.getVillagerTypeId());
            if (type != null) for (ResourceLocation goal : type.goals()) {
                if (Millenaire.getGoalRegistry().get(goal) instanceof GatheringGoal g && !isCottage(g.getGatheringType())
                    && MAKES.computeIfAbsent(g.getGatheringType(), Cottage::makes).contains(item)) return true;
            }
        }
        return false;
    }

    private static Set<String> makes(GatheringType type) {
        Set<String> out = new HashSet<>();
        JsonObject p = type.handlerParams();
        if (p != null && !type.handlerId().equals("take_from_building")) for (String list : new String[]{"outputs", "loot", "harvestItems", "bonusItems"}) {
            if (p.has(list)) for (JsonElement e : p.getAsJsonArray(list)) out.add(e.getAsJsonObject().get("item").getAsString());
        }
        if (type.handlerId().equals("shearing")) out.add("minecraft:white_wool");
        return out;
    }
}
