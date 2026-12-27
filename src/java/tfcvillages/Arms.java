package tfcvillages;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.millenaire.combat.CombatHelper;

/** Villagers fight with TFC's weapons where Millenaire gave them vanilla ones. What they hold decides how hard they hit. */
final class Arms {
    private static final String LIGHT = "tfc:metal/javelin/bronze", HEAVY = "tfc:metal/mace/bronze", BEST = "tfc:metal/mace/steel";
    private static final Map<String, String> WEAPONS = Map.of(
        "minecraft:wooden_sword", LIGHT, "minecraft:golden_sword", LIGHT, "minecraft:stone_sword", LIGHT, "minecraft:iron_sword", HEAVY, "minecraft:diamond_sword", BEST);
    private static final Map<String, String> WORK_TOOLS = Map.of(
        "minecraft:wooden_axe", "tfc:stone/axe/sedimentary", "minecraft:iron_axe", "tfc:metal/axe/wrought_iron", "minecraft:wooden_hoe", "tfc:stone/hoe/sedimentary",
        "minecraft:wooden_shovel", "tfc:stone/shovel/sedimentary", "minecraft:wooden_pickaxe", "tfc:metal/pickaxe/copper");

    private Arms() {}

    /** Before the ids of a villager file are translated: the weapon a villager falls back on, and swords carried from the start. Carried axes are for work and stay. */
    static void equip(JsonObject villager) {
        JsonElement w = villager.get("default_weapon");
        if (w != null && w.isJsonPrimitive()) {
            String to = WEAPONS.getOrDefault(w.getAsString(), WORK_TOOLS.get(w.getAsString()));
            if (to != null) villager.addProperty("default_weapon", to);
        }
        if (villager.get("initial_inventory") instanceof JsonObject carried) for (Map.Entry<String, String> e : WEAPONS.entrySet()) {
            JsonElement count = carried.remove(e.getKey());
            if (count != null) carried.addProperty(e.getValue(), count.getAsInt() + (carried.has(e.getValue()) ? carried.get(e.getValue()).getAsInt() : 0));
        }
    }

    /** Adds TFC's weapons to Millenaire's ranking, so that a villager who owns one uses it. A Norman sword does 7 damage and ranks 100. */
    static boolean rank(JsonObject file) {
        JsonObject all = file.get("categories") instanceof JsonObject c ? c : file;
        if (!(all.get("weaponshandtohand") instanceof JsonArray list)) return false;
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (!id.getNamespace().equals("tfc") || !id.getPath().matches("metal/(sword|mace|axe|javelin)/[a-z_]+|stone/(axe|javelin)/[a-z_]+")) continue;
            double damage = CombatHelper.weaponDamage(new ItemStack(item));
            if (damage <= 0) continue;
            JsonObject entry = new JsonObject();
            entry.addProperty("item", id.toString());
            entry.add("priority", new JsonPrimitive((int) Math.round(damage * 100 / 7)));
            list.add(entry);
        }
        return true;
    }
}
