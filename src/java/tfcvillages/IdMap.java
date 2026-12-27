package tfcvillages;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** The vanilla to TFC id table. Holds plain strings only, so it is safe to use before registries exist. */
public final class IdMap {
    static final Map<String, String> ITEMS = new HashMap<>();
    static final Map<String, String> BLOCKS = new HashMap<>();
    static final Map<String, String> ENTITIES = new HashMap<>();
    /** Where a building's price must name the block it really gets. */
    static final Map<String, String> PAY = new HashMap<>();
    /** Vanilla ids with no TFC counterpart. Entries that use them are left out. */
    static final Set<String> DROP = new HashSet<>();

    static {
        try (InputStreamReader in = new InputStreamReader(IdMap.class.getResourceAsStream("/tfcvillages/map.json"), StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(in).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("items").entrySet()) ITEMS.put(e.getKey(), e.getValue().getAsString());
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("blocks").entrySet()) BLOCKS.put(e.getKey(), e.getValue().getAsString());
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("entities").entrySet()) ENTITIES.put(e.getKey(), e.getValue().getAsString());
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("pay").entrySet()) PAY.put(e.getKey(), e.getValue().getAsString());
            for (JsonElement e : root.getAsJsonArray("drop")) DROP.add(e.getAsString());
        } catch (Exception e) {
            throw new IllegalStateException("Millenaire: TerraFirmaGreg Compat could not read its id table", e);
        }
    }

    private IdMap() {
    }

    static String item(String id) {
        return ITEMS.getOrDefault(id, id);
    }

    static String block(String id) {
        return BLOCKS.getOrDefault(id, id);
    }
}
