package tfcvillages;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Small changes to Millenaire's shops, prices and quests, applied as each file is read. Written by tools/mkpatch.py. */
final class Edits {
    private static JsonObject all;

    private Edits() {
    }

    static synchronized JsonArray of(String path) throws IOException {
        if (all == null) try (InputStream in = Edits.class.getResourceAsStream("/tfcvillages/patch.json")) {
            all = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
        String p = path.replace('\\', '/').toLowerCase(Locale.ROOT);
        return all.has(p) ? all.getAsJsonArray(p) : null;
    }

    /** Leaves alone whatever is not there, as another content pack may have changed it already. */
    static void apply(JsonElement root, JsonArray edits) {
        for (JsonElement e : edits) {
            JsonArray edit = e.getAsJsonArray(), path = edit.get(1).getAsJsonArray();
            JsonElement at = root;
            for (int i = 0; i < path.size() - 1 && at != null; i++) at = step(at, path.get(i));
            if (at == null || !at.isJsonObject()) continue;
            JsonObject o = at.getAsJsonObject();
            String key = path.get(path.size() - 1).getAsString();
            switch (edit.get(0).getAsString()) {
                case "remove" -> o.remove(key);
                case "set" -> o.add(key, edit.get(2).deepCopy());
                case "without" -> {
                    if (o.has(key) && o.get(key).isJsonArray()) for (JsonElement gone : edit.get(2).getAsJsonArray()) while (o.getAsJsonArray(key).remove(gone)) { }
                }
                case "with" -> {
                    if (o.has(key) && o.get(key).isJsonArray()) for (JsonElement add : edit.get(2).getAsJsonArray()) if (!o.getAsJsonArray(key).contains(add)) o.getAsJsonArray(key).add(add);
                }
                default -> throw new IllegalStateException("unknown edit " + edit);
            }
        }
    }

    private static JsonElement step(JsonElement at, JsonElement step) {
        if (step.isJsonObject()) {
            if (at.isJsonArray()) for (JsonElement x : at.getAsJsonArray()) {
                if (x.isJsonObject() && x.getAsJsonObject().has("id") && x.getAsJsonObject().get("id").equals(step.getAsJsonObject().get("id"))) return x;
            }
            return null;
        }
        if (step.getAsJsonPrimitive().isNumber()) return at.isJsonArray() && step.getAsInt() < at.getAsJsonArray().size() ? at.getAsJsonArray().get(step.getAsInt()) : null;
        return at.isJsonObject() ? at.getAsJsonObject().get(step.getAsString()) : null;
    }
}
