package tfcvtest;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import net.dries007.tfc.common.blockentities.CropBlockEntity;
import net.dries007.tfc.common.entities.livestock.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import org.millenaire.Millenaire;
import org.millenaire.building.*;
import org.millenaire.culture.*;
import org.millenaire.entity.MillVillager;
import org.millenaire.goal.*;
import org.millenaire.goal.gathering.*;
import org.millenaire.village.*;

/** Has real villagers do each of their jobs once, in their real workplace, with the ingredients at hand. */
final class Bench {
    static Item item(String id) { return BuiltInRegistries.ITEM.getOptional(new ResourceLocation(id)).orElse(Items.AIR); }

    static void wipe(ServerLevel l, Village v) {
        for (BuildingInstance b : v.getBuildings()) if (b.getInventory() != null) {
            for (BlockPos p : b.getInventory().getChestPositions()) if (l.getBlockEntity(p) instanceof Container c) for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) c.setItem(i, ItemStack.EMPTY);
            for (BlockPos p : b.getFurnacePositions()) if (l.getBlockEntity(p) instanceof AbstractFurnaceBlockEntity f) for (int i = 0; i < 3; i++) f.setItem(i, ItemStack.EMPTY);
            b.getInventory().invalidateCache();
        }
    }

    static Map<Item, Integer> count(ServerLevel l, Village v, MillVillager m) {
        Map<Item, Integer> t = new HashMap<>(m.getInventory().getAll());
        for (BuildingInstance b : v.getBuildings()) if (b.getInventory() != null) { b.getInventory().invalidateCache(); b.getInventory().scanChests(l).forEach((k, n) -> t.merge(k, n, Integer::sum)); }
        return t;
    }

    static void give(ServerLevel l, Village v, MillVillager m, String id, int n) {
        List<Item> items = new ArrayList<>();
        if (id.startsWith("#")) { if (id.contains("log") || id.contains("fuel")) items.add(item("tfc:wood/log/oak")); else for (var h : BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, new ResourceLocation(id.substring(1))))) { items.add(h.value()); break; } }
        else items.add(item(id));
        for (Item i : items) if (i != Items.AIR) for (BuildingInstance b : v.getBuildings()) if (b.getInventory() != null && b.isOperational()) b.getInventory().add(l, i, i.getMaxStackSize() == 1 ? 5 : n);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    static BlockState with(BlockState s, String k, int n) {
        Property p = s.getBlock().getStateDefinition().getProperty(k);
        return p instanceof IntegerProperty && p.getPossibleValues().contains(n) ? (BlockState) s.setValue(p, n) : s;
    }

    static String run(ServerLevel l, String culture) throws Exception {
        StringBuilder out = new StringBuilder();
        Map<String, Integer> tally = new TreeMap<>();
        for (Village v : TestMod.villages(l)) {
            if (!v.getCultureId().getPath().equals(culture)) continue;
            Map<String, List<MillVillager>> by = new TreeMap<>();
            for (Entity e : l.getAllEntities()) if (e instanceof MillVillager m && v.getVillagerRecords().containsKey(m.getUUID())) by.computeIfAbsent(m.getVillagerTypeId().getPath(), k -> new ArrayList<>()).add(m);
            Map<String, String> best = new TreeMap<>();
            for (var en : by.entrySet()) for (ResourceLocation g : ModCultures.getVillagerType(en.getValue().get(0).getVillagerTypeId()).goals()) {
                if (Millenaire.getGoalRegistry().get(g) instanceof org.millenaire.goal.impl.SpotGatheringGoal sg) {
                    String r = spot(l, v, en.getValue().get(0), sg) + " [" + en.getKey().substring(en.getKey().indexOf('/') + 1) + "]", old = best.get(g.getPath());
                    if (old == null || !old.startsWith("OK") && r.startsWith("OK")) best.put(g.getPath(), r);
                    continue;
                }
                if (!(Millenaire.getGoalRegistry().get(g) instanceof GatheringGoal goal)) continue;
                String r = "";
                for (MillVillager m : en.getValue()) { r = one(l, v, m, goal); if (r.startsWith("OK")) break; }
                String k = g.getPath(), old = best.get(k), now = r + " [" + en.getKey().substring(en.getKey().indexOf('/') + 1) + "]";
                if (old == null || !old.startsWith("OK") && r.startsWith("OK")) best.put(k, now);
            }
            best.forEach((k, r) -> { tally.merge(r.split(" ")[0], 1, Integer::sum); out.append(k).append(": ").append(r).append("\n"); });
        }
        Files.writeString(Path.of("bench_" + culture + ".txt"), out.toString());
        return culture + " " + tally;
    }

    /** Jobs written in code: mud bricks, silk, snails. Lets the blocks ripen by their own random ticks, then has the villager work a spot. */
    static String spot(ServerLevel l, Village v, MillVillager m, org.millenaire.goal.impl.SpotGatheringGoal g) {
        try {
            GoalContext ctx = new GoalContext(m, v, l, 3000, l.getGameTime());
            wipe(l, v); m.getInventory().clear();
            var f = new HashMap<String, Object>();
            for (var x : g.getClass().getDeclaredFields()) if (!java.lang.reflect.Modifier.isStatic(x.getModifiers())) { x.setAccessible(true); f.put(x.getName(), x.get(g)); }
            var finder = (org.millenaire.goal.impl.SpotGatheringGoal.SpotFinder) f.get("spotFinder"); var cond = (org.millenaire.goal.impl.SpotGatheringGoal.SpotCondition) f.get("spotCondition"); var act = (org.millenaire.goal.impl.SpotGatheringGoal.SpotAction) f.get("action");
            List<BlockPos> spots = new ArrayList<>();
            for (BuildingInstance b : v.getOperationalBuildingsWithTag((String) f.get("buildingTag"))) spots.addAll(finder.getPositions(b));
            if (spots.isEmpty()) return "NOPLACE village has no " + f.get("buildingTag");
            String name = g.id().getPath(); Map<String, Integer> was = new TreeMap<>(), now = new TreeMap<>();
            if (name.equals("dry_brick")) for (BlockPos s : spots) l.setBlock(s, Blocks.AIR.defaultBlockState(), 2);
            else if (name.equals("gather_brick")) for (BlockPos s : spots) l.setBlock(s, org.millenaire.block.ModBlocks.WET_BRICK.get().defaultBlockState(), 2);
            for (BlockPos s : spots) was.merge(TestMod.id(l.getBlockState(s)), 1, Integer::sum);
            int ready = 0, ticks = 0;
            while (ready == 0 && ticks < 60) { ticks++; for (BlockPos s : spots) { l.getBlockState(s).randomTick(l, s, l.random); } for (BlockPos s : spots) if (cond.test(l, s)) ready++; }
            if (ready == 0) return "NOTRIPE after 60 ticks " + was + " light " + l.getMaxLocalRawBrightness(spots.get(0).above()) + " above " + TestMod.id(l.getBlockState(spots.get(0).above()));
            if (!g.canStart(ctx)) return "CANNOTSTART spots " + spots.size() + " ready " + ready;
            for (BlockPos s : spots) if (cond.test(l, s)) { act.perform(ctx, s); now.merge(TestMod.id(l.getBlockState(s)), 1, Integer::sum); }
            for (Item i : m.getInventory().getAll().keySet()) if (TestMod.DELETED.contains(BuiltInRegistries.ITEM.getKey(i).toString())) return "DELETED made " + i;
            return "OK spots " + spots.size() + " " + was + " ready after " + ticks + " random ticks, carrying " + m.getInventory().getAll() + " left " + now;
        } catch (Throwable e) { return "ERROR " + e; }
    }

    static String one(ServerLevel l, Village v, MillVillager m, GatheringGoal goal) {
        GatheringType t = goal.getGatheringType(); GatheringHandler h = goal.getHandler(); JsonObject p = t.handlerParams();
        GoalContext ctx = new GoalContext(m, v, l, 3000, l.getGameTime());
        try {
            wipe(l, v);
            m.getInventory().clear();
            for (String k : new String[]{"inputs"}) if (p.has(k)) for (JsonElement e : p.getAsJsonArray(k)) give(l, v, m, e.getAsJsonObject().get("item").getAsString(), 260);
            for (String k : new String[]{"seedItem", "collectGood"}) if (p.has(k)) give(l, v, m, p.get(k).getAsString(), 260);
            String soil = p.has("soilSubtype") ? p.get("soilSubtype").getAsString() : null;
            List<BlockPos> soils = new ArrayList<>(), trees = new ArrayList<>();
            for (BuildingInstance b : v.getBuildings()) if (b.isOperational()) { soils.addAll(b.getSoilPositions(soil)); for (SpecialPoint s : b.getPointsByType("treeSpawn")) trees.add(s.pos()); }
            switch (t.handlerId()) {
                case "planting", "flower_planting", "cocoa_planting" -> { for (BlockPos s : soils) { BlockPos a = t.handlerId().startsWith("cocoa") ? s : s.above(); if (!l.getBlockState(a).isAir()) { l.setBlock(a, Blocks.AIR.defaultBlockState(), 2); l.setBlock(a.above(), l.getBlockState(a.above()).getBlock() instanceof BushBlock ? Blocks.AIR.defaultBlockState() : l.getBlockState(a.above()), 2); } } }
                case "harvesting" -> {
                    Block c = tfcvillages.Bridge.find(p.get("targetBlock").getAsString());
                    boolean crop = c instanceof CropBlock || p.has("targetState");
                    for (BlockPos s : soils) {
                        tfcvillages.Bridge.setBlock(l, s, (crop ? Blocks.FARMLAND : Blocks.GRASS_BLOCK).defaultBlockState(), 2);
                        BlockState st = c.defaultBlockState();
                        if (p.has("targetState")) for (var e : p.getAsJsonObject("targetState").entrySet()) st = with(st, e.getKey(), e.getValue().getAsInt());
                        l.setBlock(s.above(), st, 2);
                        if (l.getBlockEntity(s.above()) instanceof CropBlockEntity ce) { ce.setGrowth(1); ce.setYield(1); }
                    }
                }
                case "paddy_harvesting", "paddy_planting" -> { for (BlockPos s : soils) if (l.getBlockState(s).getBlock() instanceof org.millenaire.block.RicePaddyBlock) l.setBlock(s, with(l.getBlockState(s).setValue(org.millenaire.block.RicePaddyBlock.PLANTED, t.handlerId().endsWith("harvesting")), "age", t.handlerId().endsWith("harvesting") ? 7 : 0), 2); }
                case "cocoa_harvesting" -> { for (BlockPos s : soils) if (l.getBlockState(s).getBlock() instanceof CocoaBlock) l.setBlock(s, l.getBlockState(s).setValue(CocoaBlock.AGE, 2), 2); }
                case "sapling_planting" -> { for (BlockPos s : trees) l.setBlock(s, Blocks.AIR.defaultBlockState(), 2); }
                case "chopping" -> { for (BlockPos s : trees) for (int i = 0; i < 4; i++) l.setBlock(s.above(i), item("tfc:wood/log/oak") instanceof BlockItem bi ? bi.getBlock().defaultBlockState() : null, 2); }
                case "fruit_harvesting" -> {
                    Block leaf = tfcvillages.Bridge.find(p.get("targetBlock").getAsString());
                    for (BuildingInstance b : v.getBuildings()) for (SpecialPoint s : b.getPointsByType("treeSpawn")) if (s.subtype() != null && p.get("targetBlock").getAsString().contains(s.subtype())) l.setBlock(s.pos().above(3), with(leaf.defaultBlockState(), p.get("ageProperty").getAsString(), p.get("ripeAge").getAsInt()), 2);
                }
                case "breeding", "slaughter", "shearing" -> {
                    String tag = p.get("buildingTag").getAsString(), type = p.has("animalType") ? p.get("animalType").getAsString() : "tfc:sheep";
                    if (p.has("foodItems")) for (JsonElement e : p.getAsJsonArray("foodItems")) give(l, v, m, e.getAsString(), 10);
                    for (BuildingInstance b : v.getOperationalBuildingsWithTag(tag)) {
                        EntityType<?> et = EntityType.byString(type).orElse(null);
                        int have = l.getEntitiesOfClass(Animal.class, new net.minecraft.world.phys.AABB(b.getFootprintCentre()).inflate(15), a -> a.getType() == et).size(), want = t.handlerId().equals("slaughter") ? b.getPointsByType("animalSpawn").size() + 4 : 3;
                        for (int i = have; i < want && et != null; i++) { Entity a = et.create(l); a.moveTo(b.getFootprintCentre().above(), 0, 0); tfcvillages.Livestock.joinHerd(l, a); }
                        for (Animal a : l.getEntitiesOfClass(Animal.class, new net.minecraft.world.phys.AABB(b.getFootprintCentre()).inflate(15), a -> a.getType() == et)) if (a instanceof TFCAnimalProperties q) { if (a instanceof ProducingMammal w) w.setProducedTick(0); q.setLastFed(q.getCalendar().getTotalDays() - 2); q.setFamiliarity(0.5f); }
                    }
                }
                default -> { }
            }
            if (t.handlerId().equals("smelting")) give(l, v, m, "tfc:wood/log/oak", 32);
            if (t.handlerId().startsWith("cocoa")) for (BlockPos s : soils) for (BlockPos q : BlockPos.betweenClosed(s.offset(-1, -3, -1), s.offset(1, 0, 1)))
                if (l.getBlockState(q).getBlock() instanceof net.minecraft.world.level.block.SaplingBlock sap) { TestMod.COCOA++; sap.advanceTree(l, q.immutable(), l.getBlockState(q).setValue(net.minecraft.world.level.block.SaplingBlock.STAGE, 1), l.random); }
            if (t.handlerId().equals("cocoa_planting")) for (BlockPos s : soils) if (l.getBlockState(s).getBlock() instanceof CocoaBlock) l.setBlock(s, Blocks.AIR.defaultBlockState(), 2);
            if (t.handlerId().equals("cocoa_harvesting")) for (BlockPos s : soils) for (Direction d : Direction.Plane.HORIZONTAL) if (l.getBlockState(s).isAir() && tfcvillages.Bridge.is(l.getBlockState(s.relative(d)), Blocks.JUNGLE_LOG)) l.setBlock(s, Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.FACING, d).setValue(CocoaBlock.AGE, 2), 2);
            Map<Item, Integer> before = count(l, v, m);
            if (!h.canStart(ctx, t)) {
                if (t.handlerId().equals("planting")) { Block c = tfcvillages.Bridge.find(p.get("cropBlock").getAsString()); if (soils.isEmpty()) return "NOPLOT no plots here"; if (soils.stream().allMatch(s -> tfcvillages.Farming.choose(l, c, s) == null)) return "SEASON waits for better weather"; }
                if ((t.handlerId().contains("plant") || t.handlerId().contains("harvest")) && soils.isEmpty() && trees.isEmpty()) return "NOPLOT no plots here";
                String tag = p.has("buildingTag") ? p.get("buildingTag").getAsString() : p.has("requiredTag") ? p.get("requiredTag").getAsString() : null;
                if (tag != null && v.getOperationalBuildingsWithTag(tag).isEmpty()) return "NOPLACE village has no " + tag;
                if (t.handlerId().equals("mining") && p.has("sourceSubtype") && v.getBuildings().stream().noneMatch(b -> b.getPointsByType("source").stream().anyMatch(s -> p.get("sourceSubtype").getAsString().equals(s.subtype())))) return "NOPLACE no such deposit here";
                if (t.handlerId().equals("fruit_harvesting") && ctx.resolveHomeBuilding().map(b -> b.getPointsByType("treeSpawn").isEmpty()).orElse(true)) return "NOPLACE no tree at home";
                if (t.handlerId().startsWith("cocoa")) { Map<String, Integer> near = new TreeMap<>(); for (BlockPos s : soils) for (Direction d : Direction.Plane.HORIZONTAL) near.merge(TestMod.id(l.getBlockState(s.relative(d))), 1, Integer::sum); return "CANNOTSTART cocoa plots " + soils.size() + " trees grown " + TestMod.COCOA + " beside " + near; }
                if (t.handlerId().equals("smelting")) { StringBuilder sb = new StringBuilder(); ctx.resolveHomeBuilding().ifPresent(b -> { sb.append(b.getPlanId().getPath()).append(" furnaces ").append(b.getFurnacePositions().size()).append(" pits ").append(b.getFirePitPositions().size()); for (BlockPos f : b.getFirePitPositions()) sb.append(" ").append(TestMod.id(l.getBlockState(f))).append(" ").append(l.getBlockEntity(f)); sb.append(" has ").append(b.getInventory() == null ? "none" : b.getInventory().getCount(l, item(p.getAsJsonArray("inputs").get(0).getAsJsonObject().get("item").getAsString()))).append(" burnable ").append(org.millenaire.block.FirePitBlockEntity.isFirePitBurnable(new ItemStack(item(p.getAsJsonArray("inputs").get(0).getAsJsonObject().get("item").getAsString())), l)); }); return "CANNOTSTART " + sb; }
                return "CANNOTSTART " + t.handlerId() + " " + p;
            }
            GatheringTarget target = h.findTarget(ctx, t, null);
            if (target == null) return "NOTARGET " + t.handlerId();
            for (int i = 0; i < 12 && !h.performAction(ctx, t, target); i++) if (target instanceof GatheringTarget.EntityTarget et) et.entity().invulnerableTime = 0;
            Map<Item, Integer> after = count(l, v, m);
            Map<String, Integer> gain = new TreeMap<>(), loss = new TreeMap<>();
            Set<Item> all = new HashSet<>(before.keySet()); all.addAll(after.keySet());
            for (Item i : all) { int d = after.getOrDefault(i, 0) - before.getOrDefault(i, 0); String n = BuiltInRegistries.ITEM.getKey(i).toString(); if (d > 0) { gain.put(n, d); if (TestMod.DELETED.contains(n)) return "DELETED made " + n; } else if (d < 0) loss.put(n, d); }
            if (t.handlerId().equals("smelting")) { for (BuildingInstance b : v.getBuildings()) { for (BlockPos f : b.getFurnacePositions()) if (l.getBlockEntity(f) instanceof AbstractFurnaceBlockEntity x && !x.getItem(0).isEmpty()) return "OK furnace loaded " + loss; for (BlockPos f : b.getFirePitPositions()) if (l.getBlockEntity(f) instanceof org.millenaire.block.FirePitBlockEntity x && !x.getInputItem(0).isEmpty()) return "OK fire pit loaded " + loss; } return "NOOUTPUT furnace empty"; }
            if (p.has("outputs")) { for (JsonElement e : p.getAsJsonArray("outputs")) { String n = BuiltInRegistries.ITEM.getKey(tfcvillages.Bridge.item(item(e.getAsJsonObject().get("item").getAsString()))).toString(); if (!gain.containsKey(n)) return "NOOUTPUT wanted " + n + " got " + gain + " used " + loss; } return "OK " + loss + " -> " + gain; }
            if (t.handlerId().contains("plant")) { String b = target instanceof GatheringTarget.BlockTarget bt ? TestMod.id(l.getBlockState(bt.pos())) + " + " + TestMod.id(l.getBlockState(bt.pos().above())) : ""; boolean air = b.endsWith("minecraft:air") && !t.handlerId().startsWith("cocoa") && !t.handlerId().startsWith("sapling") && !t.handlerId().startsWith("paddy"); return (air || t.handlerId().startsWith("sapling") && b.startsWith("minecraft:air") ? "NOOUTPUT planted nothing " : "OK planted ") + b; }
            if (t.handlerId().equals("breeding")) return "OK fed " + loss;
            if (t.handlerId().equals("take_from_building") && !m.getInventory().isEmpty()) return "OK fetched " + m.getInventory().getAll();
            return gain.isEmpty() ? "NOOUTPUT nothing gained " + t.handlerId() : "OK got " + gain;
        } catch (Throwable e) {
            java.io.StringWriter w = new java.io.StringWriter(); e.printStackTrace(new java.io.PrintWriter(w));
            return "ERROR " + w.toString().replace("\n", " ").substring(0, Math.min(500, w.toString().length()));
        }
    }
}
