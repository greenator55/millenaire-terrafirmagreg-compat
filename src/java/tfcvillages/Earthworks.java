package tfcvillages;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import org.millenaire.building.BuildingPlan;
import org.millenaire.building.SpecialPoint;
import org.millenaire.building.TemplateLoader;
import org.millenaire.content.ContentFs;
import org.millenaire.content.Resource;
import org.millenaire.culture.ModCultures;

/**
 * Blueprints heap loose earth into mounds, terraces, cave roofs and cellar ceilings, both as blocks and through their "keep the ground"
 * markers, which lay ground wherever they are. TFC lets such earth slide, so mud brick takes its place wherever it would. Each stage of a
 * building is judged together with the stages under it, by TFC's own landslide rule.
 */
public final class Earthworks {
    private static final Set<String> LOOSE = Set.of("minecraft:dirt", "minecraft:grass_block", "minecraft:coarse_dirt", "minecraft:podzol", "minecraft:mycelium",
        "minecraft:rooted_dirt", "minecraft:dirt_path", "minecraft:sand", "minecraft:red_sand", "minecraft:gravel", "minecraft:mud", "minecraft:clay", "minecraft:farmland");
    private static final String[] NOT_SOLID = {"mock_", "torch", "grass", "fern", "flower", "poppy", "dandelion", "orchid", "tulip", "bluet", "water", "lava", "door",
        "ladder", "carpet", "banner", "sign", "fence", "pane", "bars", "bed", "sapling", "crop", "wheat", "carrots", "potatoes", "snow", "slab", "stairs", "chest", "panel", "pot",
        "vine", "leaves", "button", "lever", "_wall", "path_"};
    private static final String KEPT = "kept ground", SOURCE = "source", STABLE = "tfc:mud_bricks/loam", PLANTED = "tfc:peat_grass";
    private static final String[] PLANTS = {"poppy", "dandelion", "orchid", "tulip", "bluet", "daisy", "allium", "cornflower", "lily", "bush", "peony", "lilac", "sunflower", "fern", "sapling",
        "short_grass", "tall_grass", "large_fern"};
    private static final Map<ResourceLocation, Work> DONE = new ConcurrentHashMap<>();
    private static final ThreadLocal<Work> CURRENT = new ThreadLocal<>();

    /** Spots of one stage, in its own coordinates, that need mud brick, or peat (which does not slide either) where a plant stands on them. */
    private record Work(BuildingPlan plan, Map<Long, String> spots) {
    }

    private Earthworks() {
    }

    public static void begin(BuildingPlan plan, ContentFs files) {
        if (plan != null && files != null) CURRENT.set(work(plan, files));
    }

    public static void end() {
        CURRENT.remove();
    }

    /** Applies the finding to a stage's file as it is read. */
    public static void shore(CompoundTag nbt) {
        Work work = CURRENT.get();
        CURRENT.remove(); // it belongs to this one file
        if (work == null || work.spots.isEmpty() || nbt == null || !nbt.contains("palette", 9)) return;
        ListTag palette = nbt.getList("palette", 10), blocks = nbt.getList("blocks", 10);
        int stable = palette.size();
        for (String name : new String[]{STABLE, PLANTED}) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Name", name);
            palette.add(entry);
        }
        Map<Long, String> left = new HashMap<>(work.spots);
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag b = blocks.getCompound(i);
            ListTag p = b.getList("pos", 3);
            String to = left.remove(key(p.getInt(0), p.getInt(1), p.getInt(2)));
            if (to != null) {
                b.putInt("state", to.equals(STABLE) ? stable : stable + 1);
                b.remove("nbt");
            }
        }
        // earth from an earlier stage that this one digs free
        for (Map.Entry<Long, String> e : left.entrySet()) {
            long k = e.getKey();
            CompoundTag b = new CompoundTag();
            ListTag p = new ListTag();
            p.add(IntTag.valueOf(x(k)));
            p.add(IntTag.valueOf(y(k)));
            p.add(IntTag.valueOf(z(k)));
            b.put("pos", p);
            b.putInt("state", e.getValue().equals(STABLE) ? stable : stable + 1);
            blocks.add(b);
        }
    }

    /** The markers of a stage, without those whose ground would slide. */
    public static List<SpecialPoint> points(BuildingPlan plan) {
        Work work = work(plan, TemplateLoader.cultureFsFor(plan));
        if (work.spots.isEmpty()) return plan.specialPoints();
        List<SpecialPoint> out = new ArrayList<>(plan.specialPoints());
        out.removeIf(p -> p.isType("preserve_ground") && work.spots.containsKey(key(p.pos().getX(), p.pos().getY(), p.pos().getZ())));
        return out;
    }

    private static Work work(BuildingPlan plan, ContentFs files) {
        Work old = DONE.get(plan.id());
        if (old != null && old.plan == plan) return old;
        Work now = new Work(plan, find(plan, files));
        DONE.put(plan.id(), now);
        return now;
    }

    /** Heights here count from the first block above the ground, which every stage of a building shares. */
    private static Map<Long, String> find(BuildingPlan plan, ContentFs files) {
        String id = plan.id().getPath(), file = plan.nbtPath();
        int cut = id.lastIndexOf('_'), fileCut = file.lastIndexOf('_'), stage;
        try {
            stage = Integer.parseInt(id.substring(cut + 1));
            if (!file.endsWith("_" + stage)) return Map.of();
        } catch (NumberFormatException e) {
            return Map.of();
        }
        Map<Long, String> at = new HashMap<>();
        Set<Long> fixed = new java.util.HashSet<>();
        Map<Long, String> spots = Map.of();
        int[] size = new int[3];
        for (int s = 0; s <= stage; s++) {
            BuildingPlan p = s == stage ? plan : ModCultures.getBuildingPlan(new ResourceLocation(plan.id().getNamespace(), id.substring(0, cut + 1) + s));
            if (p == null) continue;
            Optional<Resource> found = files.findFirst(file.substring(0, fileCut + 1) + s + ".nbt");
            if (found.isEmpty()) continue;
            CompoundTag nbt;
            try (InputStream in = found.get().open()) {
                nbt = TemplateLoader.readCompressed(in, TemplateLoader.accounterFor(found.get().kind()));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            if (!nbt.contains("palette", 9)) continue;
            ListTag palette = nbt.getList("palette", 10), blocks = nbt.getList("blocks", 10), dims = nbt.getList("size", 3);
            String[] names = new String[palette.size()];
            for (int i = 0; i < names.length; i++) names[i] = name(palette.getCompound(i));
            for (int i = 0; i < blocks.size(); i++) {
                CompoundTag b = blocks.getCompound(i);
                ListTag q = b.getList("pos", 3);
                long k = key(q.getInt(0), q.getInt(1) + p.groundLevel(), q.getInt(2));
                at.put(k, names[b.getInt("state")]);
                fixed.remove(k);
            }
            for (int i = 0; i < 3; i++) size[i] = Math.max(size[i], dims.getInt(i));
            Set<Long> now = new java.util.HashSet<>();
            for (Map.Entry<Long, String> e : at.entrySet()) {
                long k = e.getKey();
                if ((e.getValue().equals(KEPT) || LOOSE.contains(e.getValue())) && !fixed.contains(k) && slides(at, x(k), y(k), z(k), s == 0)) now.add(k);
            }
            fixed.addAll(now);
            if (s == stage) {
                spots = new HashMap<>();
                for (long k : now) {
                    int y = y(k) - p.groundLevel();
                    if (y >= 0 && y < dims.getInt(1) && x(k) < dims.getInt(0) && z(k) < dims.getInt(2)) spots.put(key(x(k), y, z(k)), plant(at.get(key(x(k), y(k) + 1, z(k)))) ? PLANTED : STABLE);
                }
            }
        }
        return spots;
    }

    private static String name(CompoundTag entry) {
        String name = entry.getString("Name");
        if (name.equals("millenaire:mock_free") && LOOSE.contains("minecraft:" + entry.getCompound("Properties").getString("material"))) return "minecraft:" + entry.getCompound("Properties").getString("material");
        if (entry.getCompound("Properties").getString("type").startsWith("preserve_ground")) return KEPT;
        return name.equals("millenaire:mock_soil") && !entry.getCompound("Properties").getString("crop").equals("cacao") || name.equals("millenaire:mock_source")
            || name.equals("millenaire:mock_free") ? SOURCE : name;
    }

    /** Above ground, earth must be safe before its neighbours are laid, as builders work block by block. */
    private static boolean slides(Map<Long, String> at, int x, int y, int z, boolean first) {
        String under = at.get(key(x, y - 1, z));
        if (under != null ? !solid(under) : y - 1 >= 0 || first && dug(at, x, y - 1, z)) return true;
        if (y < 0 && solid(at, x, y + 1, z)) return false;
        int sides = 0;
        boolean open = false;
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            if (solid(at, x + d[0], y, z + d[1])) sides++;
            else if (!solid(at, x + d[0], y - 1, z + d[1])) open = true;
        }
        return open && (y >= 0 || sides < 2);
    }

    /** A new building's file leaves out what it digs out, but only between things it does place in that layer. */
    private static boolean dug(Map<Long, String> at, int x, int y, int z) {
        for (int below = y - 1; below > y - 24; below--) if (at.containsKey(key(x, below, z))) return true;
        return false;
    }

    private static boolean solid(Map<Long, String> at, int x, int y, int z) {
        String name = at.get(key(x, y, z));
        return name == null ? y < 0 : solid(name);
    }

    private static boolean plant(String name) {
        if (name != null) for (String s : PLANTS) if (name.contains(s)) return true;
        return "minecraft:grass".equals(name);
    }

    private static boolean solid(String name) {
        if (name.equals("minecraft:grass_block") || name.equals("minecraft:dirt_path") || name.equals("millenaire:dirt_wall")) return true;
        String path = name.substring(name.indexOf(':') + 1);
        if (path.equals("air") || path.endsWith("_air") || path.equals("structure_void")) return false;
        for (String s : NOT_SOLID) if (path.contains(s)) return false;
        return true;
    }

    private static long key(int x, int y, int z) {
        return (long) (x + 512) << 40 | (long) (y + 512) << 20 | z + 512;
    }

    private static int x(long k) {
        return (int) (k >> 40) - 512;
    }

    private static int y(long k) {
        return (int) (k >> 20 & 0xFFFFF) - 512;
    }

    private static int z(long k) {
        return (int) (k & 0xFFFFF) - 512;
    }
}
