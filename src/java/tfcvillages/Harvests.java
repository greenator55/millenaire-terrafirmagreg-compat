package tfcvillages;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.server.ServerLifecycleHooks;

/**
 * Lets a village live on whichever TFC crops its climate allows. The first crop of each family is the one Millenaire asks for.
 * When it asks for that one, any member will do. Each member stays what it is: rye is carried, stored, sold and baked as rye.
 */
public final class Harvests {
    static final Map<String, List<String>> FAMILIES = new LinkedHashMap<>();
    /** Crop blocks a farmer may sow for a job, best first. */
    static final Map<String, List<String>> CROPS = new HashMap<>();
    static final Map<String, List<String>> GOODS = new HashMap<>();
    private static final String GRAIN = "tfc:food/wheat", BREAD = "tfc:food/wheat_bread";

    static {
        List<String> grains = List.of("wheat", "barley", "rye", "oat", "maize"), roots = List.of("carrot", "onion", "beet"), stores = List.of("potato", "cabbage", "garlic");
        FAMILIES.put(GRAIN, grains.stream().map(g -> "tfc:food/" + g).toList());
        FAMILIES.put(BREAD, grains.stream().map(g -> "tfc:food/" + g + "_bread").toList());
        FAMILIES.put("tfc:food/carrot", roots.stream().map(g -> "tfc:food/" + g).toList());
        FAMILIES.put("tfc:food/potato", stores.stream().map(g -> "tfc:food/" + g).toList());
        for (List<String> f : List.of(grains, roots, stores)) CROPS.put("tfc:crop/" + f.get(0), f.stream().map(c -> "tfc:crop/" + c).toList());
        GOODS.put("wheat", FAMILIES.get(GRAIN));
        GOODS.put("bread", FAMILIES.get(BREAD));
        GOODS.put("carrot", FAMILIES.get("tfc:food/carrot"));
        GOODS.put("potato", FAMILIES.get("tfc:food/potato"));
    }

    private static final Map<Item, List<Item>> MEMBERS = new HashMap<>();
    private static final ThreadLocal<int[]> EXACT = ThreadLocal.withInitial(() -> new int[1]);

    private record Lot(Item item, int[] left) {
    }

    /** What was just taken out of a store, so that it goes into the next one as the same thing. Only valid within one tick. */
    private static final Map<Item, Deque<Lot>> MOVING = new HashMap<>();
    /** What a villager was last seen carrying of a family: deliveries look, store, and only then take it from the villager. */
    private static final Map<Item, Map<Item, Integer>> CARRIED = new HashMap<>();
    /** What has been stored that way and is still to be taken from the villager. */
    private static final Map<Item, Integer> OWED = new HashMap<>();
    private static int movingTick = -1;
    private static boolean crafting;

    private Harvests() {
    }

    static Item find(String id) {
        return BuiltInRegistries.ITEM.getOptional(new ResourceLocation(id)).orElse(null);
    }

    /** The members to use when Millenaire asks for this item, or null when it means exactly this item. */
    public static synchronized List<Item> family(Item item) {
        freshen();
        if (EXACT.get()[0] > 0 || item == null) return null;
        if (MEMBERS.isEmpty()) {
            FAMILIES.forEach((head, ids) -> {
                List<Item> items = new ArrayList<>();
                for (String id : ids) if (find(id) != null) items.add(find(id));
                if (find(head) != null) MEMBERS.put(find(head), items);
            });
        }
        return MEMBERS.get(item);
    }

    /** Within this, an item means only itself. */
    public static void exact(boolean on) {
        EXACT.get()[0] += on ? 1 : -1;
    }

    private static void freshen() {
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || !server.isSameThread() || server.getTickCount() == movingTick) return;
        movingTick = server.getTickCount();
        MOVING.clear();
        CARRIED.clear();
        OWED.clear();
        // nothing spans two ticks, so whatever is still set was left behind by an error
        EXACT.get()[0] = 0;
        Bridge.endTrade();
    }

    public static synchronized void took(Item head, Item item, int count) {
        freshen();
        if (count > 0) MOVING.computeIfAbsent(head, h -> new ArrayDeque<>()).add(new Lot(item, new int[]{count}));
    }

    public static synchronized void carrying(Item head, Map<Item, Integer> members) {
        freshen();
        CARRIED.put(head, members);
    }

    /** A villager hands over what a store already took in, so it is not on the move any more. */
    public static synchronized void handedOver(Item head, Item item, int count) {
        freshen();
        int owed = OWED.getOrDefault(head, 0), paid = Math.min(owed, count);
        if (paid > 0) OWED.put(head, owed - paid);
        took(head, item, count - paid);
    }

    /** Which members to store when a villager delivers {@code count} of a family. */
    public static synchronized Map<Item, Integer> deliver(Item head, int count) {
        freshen();
        Map<Item, Integer> carried = CARRIED.remove(head);
        if (carried == null || carried.isEmpty() || crafting) return put(head, count);
        Map<Item, Integer> out = new LinkedHashMap<>();
        int left = count;
        for (Map.Entry<Item, Integer> e : carried.entrySet()) {
            int n = Math.min(left, e.getValue());
            if (n > 0) out.put(e.getKey(), n);
            left -= n;
        }
        OWED.merge(head, count - left, Integer::sum);
        if (left > 0) out.merge(head, left, Integer::sum);
        return out;
    }

    public static synchronized void forget() {
        CARRIED.clear();
        MOVING.clear();
    }

    public static synchronized void craft(boolean start) {
        CARRIED.clear();
        MOVING.clear();
        crafting = start;
    }

    /** Which members to store when Millenaire stores {@code count} of a family. */
    public static synchronized Map<Item, Integer> put(Item head, int count) {
        freshen();
        Map<Item, Integer> out = new LinkedHashMap<>();
        if (crafting && head == find(BREAD)) return bake(count);
        Deque<Lot> lots = MOVING.get(head);
        int left = count;
        while (left > 0 && lots != null && !lots.isEmpty()) {
            Lot lot = lots.peek();
            int n = Math.min(left, lot.left[0]);
            out.merge(lot.item, n, Integer::sum);
            left -= n;
            if ((lot.left[0] -= n) == 0) lots.poll();
        }
        if (left > 0) out.merge(head, left, Integer::sum);
        return out;
    }

    /** Rye flour makes rye bread. */
    private static Map<Item, Integer> bake(int loaves) {
        Map<Item, Integer> out = new LinkedHashMap<>();
        Deque<Lot> lots = MOVING.get(find(GRAIN));
        int total = 0, made = 0;
        if (lots != null) for (Lot lot : lots) total += lot.left[0];
        Item last = find(BREAD);
        if (total > 0) for (Lot lot : lots) {
            Item bread = find(BuiltInRegistries.ITEM.getKey(lot.item) + "_bread");
            if (bread == null) continue;
            last = bread;
            int n = loaves * lot.left[0] / total;
            if (n > 0) out.merge(bread, n, Integer::sum);
            made += n;
        }
        if (made < loaves) out.merge(last, loaves - made, Integer::sum);
        return out;
    }

    static String variant(String good, String item) {
        return good + "_" + item.substring(item.lastIndexOf('/') + 1);
    }

    public static boolean isVariant(String good) {
        for (var e : GOODS.entrySet()) for (String i : e.getValue()) if (good.equals(variant(e.getKey(), i))) return true;
        return false;
    }
}
