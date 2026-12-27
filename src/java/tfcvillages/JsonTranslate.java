package tfcvillages;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;

/** Rewrites item and block ids in Millenaire's data files as they are read. The files themselves are never changed. */
public final class JsonTranslate {
    private static final Set<String> BLOCK_KEYS = Set.of("cropBlock", "targetBlock", "soilBlock", "flowers");
    private static final Set<String> METAL_GEAR = Set.of("sword", "axe", "hoe", "shovel", "pickaxe", "helmet", "chestplate", "leggings", "boots");

    private JsonTranslate() {
    }

    public static InputStream translate(String relPath, InputStream in) throws IOException {
        if (relPath == null || !relPath.endsWith(".json")) return in;
        String file = relPath.substring(relPath.lastIndexOf('/') + 1);
        byte[] raw;
        try (in) {
            raw = in.readAllBytes();
        }
        String text = new String(raw, StandardCharsets.UTF_8);
        // Tool rankings only describe what a tool is worth. They never create items, so their ids stay, and TFC's weapons join them.
        if (relPath.contains("tool_categories")) {
            try {
                JsonObject ranks = JsonParser.parseString(text).getAsJsonObject();
                if (Arms.rank(ranks)) return new ByteArrayInputStream(ranks.toString().getBytes(StandardCharsets.UTF_8));
            } catch (RuntimeException e) {
                org.slf4j.LoggerFactory.getLogger("tfcvillages").warn("Could not add TFC weapons to {}", relPath, e);
            }
            return new ByteArrayInputStream(raw);
        }
        JsonArray edits = Edits.of(relPath);
        if (edits == null && !text.contains("minecraft:") && !text.contains("\"smelting\"")) {
            return new ByteArrayInputStream(raw);
        }
        JsonElement root;
        try {
            root = JsonParser.parseString(new String(raw, StandardCharsets.UTF_8));
        } catch (RuntimeException e) {
            return new ByteArrayInputStream(raw); // let Millenaire report its own syntax errors
        }
        if (edits != null) Edits.apply(root, edits);
        if (relPath.contains("/villagers/") && root.isJsonObject()) Arms.equip(root.getAsJsonObject());
        JsonElement out = walk(root, "");
        if (out != null && out.isJsonObject()) {
            JsonObject file2 = out.getAsJsonObject();
            workshop(file, file2);
            cottage(relPath, file, file2);
            if (relPath.contains("villagers/")) fetchFuel(relPath, file2);
            offerFamilies(file2);
        }
        return new ByteArrayInputStream((out == null ? root : out).toString().getBytes(StandardCharsets.UTF_8));
    }

    /** Furnace jobs that Millenaire's own recipes still cover. */
    private static final Set<String> KEEP_FURNACE = Set.of("cook_indian_brick.json");
    private static final Set<String> BULK = Set.of("cook_stone.json", "cook_sand.json", "cook_stone_byz.json", "cook_sand_byz.json", "cook_clay.json", "cook_iron_ore.json", "relight.json");

    /** TFC has no furnace recipes for these, so they become workshop jobs that burn a log. No recipe is added for players. */
    private static void workshop(String file, JsonObject job) {
        if (!job.has("handler") || !job.get("handler").getAsString().equals("smelting") || KEEP_FURNACE.contains(file)) return;
        JsonObject p = job.getAsJsonObject("handlerParams");
        int batch = BULK.contains(file) ? 8 : 4;
        job.addProperty("handler", "crafting");
        job.addProperty("actionCooldown", 200);
        p.remove("minimumToCook");
        boolean burnsLogs = false;
        for (JsonElement e : p.getAsJsonArray("inputs")) {
            JsonObject in = e.getAsJsonObject();
            if (in.get("item").getAsString().equals("#minecraft:logs")) burnsLogs = true;
            // Only a real potato bakes into a baked potato.
            if (in.get("item").getAsString().equals("tfc:food/potato")) in.addProperty("item", "#tfcvillages:potato");
            in.addProperty("count", batch);
        }
        for (JsonElement e : p.getAsJsonArray("outputs")) e.getAsJsonObject().addProperty("count", burnsLogs ? batch / 2 : batch);
        if (!burnsLogs) {
            JsonObject fuel = new JsonObject();
            fuel.addProperty("item", "#tfcvillages:fuel");
            fuel.addProperty("count", 1);
            p.getAsJsonArray("inputs").add(fuel);
        }
    }

    private static JsonObject cottage;

    /**
     * Some building materials are made by nobody in a village and had to be sold to it. One household villager of each culture now gathers or
     * makes them, slowly and only while a project lacks them, and the town hall accepts them. Written by tools/mkcottage.py.
     */
    private static void cottage(String path, String file, JsonObject o) throws IOException {
        int i = path.indexOf("cultures/");
        if (i < 0) return;
        String rest = path.substring(i + 9), name = file.substring(0, file.length() - 5);
        if (cottage == null) try (InputStream in = JsonTranslate.class.getResourceAsStream("/tfcvillages/cottage.json")) {
            cottage = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
        JsonObject c = rest.indexOf('/') < 0 ? null : cottage.getAsJsonObject(rest.substring(0, rest.indexOf('/')));
        if (c == null) return;
        if (rest.contains("/villagers/") && name.equals(c.get("villager").getAsString()) && o.has("goals")) addMissing(o.getAsJsonArray("goals"), c.getAsJsonArray("goals"));
        // a few villagers collect things that nothing ever tells them to put down
        JsonArray home = rest.contains("/villagers/") && o.has("goals") ? c.getAsJsonObject("bring_home").getAsJsonArray(name) : null;
        if (home != null) {
            if (!o.has("bring_back_home_goods")) o.add("bring_back_home_goods", new JsonArray());
            addMissing(o.getAsJsonArray("bring_back_home_goods"), home);
            JsonArray goal = new JsonArray();
            goal.add("millenaire:bring_back_home");
            addMissing(o.getAsJsonArray("goals"), goal);
        }
        if (rest.contains("/shops/") && o.has("deliver_to")) for (JsonElement hall : c.getAsJsonArray("town_halls")) {
            if (hall.getAsString().equals(name)) addMissing(o.getAsJsonArray("deliver_to"), c.getAsJsonArray("deliver"));
        }
    }

    private static void addMissing(JsonArray to, JsonArray from) {
        for (JsonElement e : from) if (!to.contains(e)) to.add(e);
    }

    /** Whoever fires or cooks needs logs at hand. A few villagers never fetched any, as a furnace also took scraps. */
    private static void fetchFuel(String path, JsonObject villager) {
        if (!villager.has("goals") || !villager.get("goals").isJsonArray()) return;
        boolean fires = false;
        for (JsonElement g : villager.getAsJsonArray("goals")) {
            String goal = g.getAsString().substring(g.getAsString().indexOf(':') + 1);
            fires |= goal.equals("relight") || goal.startsWith("cottage_") || goal.startsWith("cook_") && !goal.equals("cook_indian_brick");
        }
        if (!fires) return;
        JsonObject goods = villager.has("required_goods") ? villager.getAsJsonObject("required_goods") : new JsonObject();
        for (String item : goods.keySet()) if (item.contains("wood/log/") || item.endsWith("coal")) return;
        goods.addProperty(path.contains("byzantines") ? "tfc:wood/log/spruce" : "tfc:wood/log/oak", 16);
        villager.add("required_goods", goods);
    }

    /** Shops deal in every grain, bread and root a village might grow, at the price of the usual one. */
    private static void offerFamilies(JsonObject o) {
        if (o.has("goods") && o.get("goods").isJsonArray()) {
            JsonArray goods = o.getAsJsonArray("goods"), extra = new JsonArray();
            for (JsonElement e : goods) {
                JsonObject g = e.getAsJsonObject();
                java.util.List<String> family = g.has("id") ? Harvests.GOODS.get(g.get("id").getAsString()) : null;
                if (family == null || !g.has("item") || !family.get(0).equals(g.get("item").getAsString())) continue;
                for (String item : family.subList(1, family.size())) {
                    JsonObject v = g.deepCopy();
                    v.addProperty("id", Harvests.variant(g.get("id").getAsString(), item));
                    v.addProperty("item", item);
                    v.addProperty("reserved_quantity", 0);
                    v.addProperty("target_quantity", 0);
                    v.addProperty("travel_book_display", false);
                    extra.add(v);
                }
            }
            goods.addAll(extra);
        }
        for (String list : new String[]{"sells", "buys", "buys_optional"}) {
            if (!o.has(list) || !o.get(list).isJsonArray()) continue;
            JsonArray ids = o.getAsJsonArray(list), extra = new JsonArray();
            for (JsonElement e : ids) {
                java.util.List<String> family = e.isJsonPrimitive() ? Harvests.GOODS.get(e.getAsString()) : null;
                if (family != null) for (String item : family.subList(1, family.size())) extra.add(Harvests.variant(e.getAsString(), item));
            }
            ids.addAll(extra);
        }
        for (String map : new String[]{"selling_price_overrides", "buying_price_overrides"}) {
            if (!o.has(map) || !o.get(map).isJsonObject()) continue;
            JsonObject prices = o.getAsJsonObject(map);
            Harvests.GOODS.forEach((good, family) -> {
                if (prices.has(good)) for (String item : family.subList(1, family.size())) prices.add(Harvests.variant(good, item), prices.get(good));
            });
        }
        for (String list : new String[]{"collect_goods", "bring_back_home_goods"}) {
            if (!o.has(list) || !o.get(list).isJsonArray()) continue;
            JsonArray items = o.getAsJsonArray(list), extra = new JsonArray();
            for (JsonElement e : items) {
                java.util.List<String> family = Harvests.FAMILIES.get(e.getAsString());
                if (family != null) for (String item : family.subList(1, family.size())) extra.add(item);
            }
            items.addAll(extra);
        }
    }

    /** Returns null when the element uses an item that has no place in TFC. */
    static JsonElement walk(JsonElement e, String key) {
        if (e.isJsonObject()) {
            JsonObject src = e.getAsJsonObject(), out = new JsonObject();
            if (src.has("item") && src.get("item").isJsonPrimitive() && IdMap.DROP.contains(src.get("item").getAsString())) return null;
            for (Map.Entry<String, JsonElement> entry : src.entrySet()) {
                String k = entry.getKey();
                if (IdMap.DROP.contains(k) || key.equals("foreign_merchant_stock") && isGear(k)) continue;
                JsonElement v = walk(entry.getValue(), k);
                if (v == null) continue;
                String nk = IdMap.item(k);
                if (out.has(nk) && isNumber(out.get(nk)) && isNumber(v)) v = new JsonPrimitive(Math.max(out.get(nk).getAsInt(), v.getAsInt()));
                out.add(nk, v);
            }
            return out;
        }
        if (e.isJsonArray()) {
            JsonArray out = new JsonArray();
            for (JsonElement v : e.getAsJsonArray()) {
                JsonElement t = walk(v, key);
                if (t != null && !(t.isJsonPrimitive() && out.contains(t) && !t.equals(v))) out.add(t);
            }
            return out;
        }
        if (e instanceof JsonNull || !e.getAsJsonPrimitive().isString()) return e;
        String s = e.getAsString();
        if (!s.startsWith("minecraft:")) return e;
        if (key.equals("animalType")) return new JsonPrimitive(IdMap.ENTITIES.getOrDefault(s, s));
        if (IdMap.DROP.contains(s)) return key.equals("icon") ? new JsonPrimitive("minecraft:paper") : null;
        return new JsonPrimitive(BLOCK_KEYS.contains(key) ? IdMap.block(s) : IdMap.item(s));
    }

    private static boolean isNumber(JsonElement e) {
        return e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber();
    }

    private static boolean isGear(String id) {
        return id.startsWith("minecraft:") && !id.startsWith("minecraft:leather_") && METAL_GEAR.contains(id.substring(id.lastIndexOf('_') + 1));
    }
}
