package tfcvillages;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The vanilla weapons that villagers fight with do not exist in this pack, so they hold a Norman one. They still hit as hard as with the weapon Millenaire gave them. */
public final class Weapons {
    /** What a villager starts with: the original's damage, and how many of the replacement are part of the start. */
    private record Start(double byDefault, double carried, int count) {}
    private static final Map<String, Map<String, Start>> STARTS = new ConcurrentHashMap<>();

    private Weapons() {}

    /** Notes the original weapons of a villager file before its ids are translated. */
    static void note(String path, JsonObject villager) {
        int i = path.indexOf("cultures/"), slash = path.indexOf('/', i + 9);
        if (i < 0 || slash < 0) return;
        Map<String, Start> found = new ConcurrentHashMap<>();
        if (villager.has("default_weapon")) put(found, villager.get("default_weapon").getAsString(), 0);
        if (villager.has("initial_inventory") && villager.get("initial_inventory").isJsonObject())
            for (Map.Entry<String, JsonElement> e : villager.getAsJsonObject("initial_inventory").entrySet()) put(found, e.getKey(), e.getValue().getAsInt());
        String key = path.substring(i + 9, slash) + "/" + path.substring(path.lastIndexOf('/') + 1, path.length() - 5);
        if (found.isEmpty()) STARTS.remove(key); else STARTS.put(key, found);
    }

    private static void put(Map<String, Start> found, String vanilla, int count) {
        double damage = damage(vanilla);
        if (damage < 0) return;
        found.merge(IdMap.item(vanilla), count == 0 ? new Start(damage, damage, 0) : new Start(-1, damage, count),
            (a, b) -> new Start(Math.max(a.byDefault, b.byDefault), b.count > 0 ? b.carried : a.carried, a.count + b.count));
    }

    /** The damage a vanilla tool adds, or -1 for anything else. */
    static double damage(String id) {
        if (!id.startsWith("minecraft:")) return -1;
        int cut = id.indexOf('_');
        int tier = cut < 0 ? -1 : switch (id.substring(10, cut)) { case "wooden", "golden" -> 0; case "stone" -> 1; case "iron" -> 2; case "diamond" -> 3; default -> -1; };
        return tier < 0 ? -1 : switch (id.substring(cut + 1)) { case "sword" -> 3 + tier; case "axe" -> tier == 0 ? 6 : 8; case "pickaxe" -> 1 + tier; case "shovel" -> 1.5 + tier; case "hoe" -> 0; default -> -1; };
    }

    /** The damage of the weapon in hand. One that the villager got later, such as from a smith, counts in full. */
    public static double inHand(String villagerType, String item, int owned, double full) {
        Map<String, Start> starts = STARTS.get(villagerType);
        Start s = starts == null ? null : starts.get(item);
        if (s == null || owned > s.count) return full;
        double original = owned == 0 && s.byDefault >= 0 ? s.byDefault : s.carried;
        return Math.min(full, original);
    }
}
