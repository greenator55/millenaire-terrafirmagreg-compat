package tfcvtest;

import java.nio.file.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.millenaire.building.*;
import org.millenaire.culture.ModCultures;
import org.millenaire.world.BuildingPlacer;

/** Builds every design there is, through every upgrade, on platforms in the sky, nudges every block, and reports what does not stay. */
final class Every {
    static final int X = 9000, Z = 9000, TOP = 200, PAD = 88, COLS = 5, BATCH = 20;
    record Job(String name, List<BuildingPlan> levels) { }
    static final class Built { Job job; BlockPos base; AABB box; Map<BlockPos, BlockState> want = new HashMap<>(); String error = ""; }
    static List<Job> jobs;
    static final List<Built> now = new ArrayList<>();

    static List<Job> jobs() {
        if (jobs == null) {
            jobs = new ArrayList<>();
            for (var ps : new TreeMap<>(ModCultures.getAllBuildingPlanSets()).values()) for (var vs : new TreeMap<>(ps.variants()).entrySet()) {
                List<BuildingPlan> l = new ArrayList<>();
                for (var lv : vs.getValue()) { var p = ModCultures.getBuildingPlan(lv.planId()); if (p != null) l.add(p); }
                jobs.add(new Job(ps.id().getPath() + "_" + vs.getKey(), l));
            }
        }
        return jobs;
    }

    static Block block(String id) { return BuiltInRegistries.BLOCK.get(new ResourceLocation(id)); }

    static String place(ServerLevel l, int batch) {
        now.clear();
        BlockState grass = block("tfc:grass/loam").defaultBlockState(), dirt = block("tfc:dirt/loam").defaultBlockState(), rock = Blocks.SMOOTH_STONE.defaultBlockState();
        for (int i = 0; i < BATCH && batch * BATCH + i < jobs().size(); i++) {
            Built b = new Built(); b.job = jobs().get(batch * BATCH + i); now.add(b);
            int w = 8, h = 8, deep = 4;
            for (var p : b.job.levels()) { w = Math.max(w, p.width()); w = Math.max(w, p.depth()); h = Math.max(h, p.height() + p.groundLevel()); deep = Math.max(deep, -p.groundLevel() + 2); }
            BlockPos c = new BlockPos(X + i % COLS * PAD + 5, TOP, Z + i / COLS * PAD + 5);
            b.box = new AABB(c.offset(-4, -deep - 1, -4), c.offset(w + 4, h + 6, w + 4));
            for (BlockPos q : BlockPos.betweenClosed(c.offset(-4, -deep, -4), c.offset(w + 3, -1, w + 3))) {
                boolean rim = q.getX() == c.getX() - 4 || q.getZ() == c.getZ() - 4 || q.getX() == c.getX() + w + 3 || q.getZ() == c.getZ() + w + 3 || q.getY() == TOP - deep;
                l.setBlock(q, rim ? rock : q.getY() == TOP - 1 ? grass : dirt, 2 | 16);
            }
            try {
                boolean first = true;
                for (var p : b.job.levels()) {
                    BlockPos o = new BlockPos(c.getX(), TOP + p.groundLevel(), c.getZ());
                    for (PlacementStep s : BuildingPlacer.compilePlacementSteps(l, p, o, Rotation.NONE)) { BlockPos q = o.offset(s.relativePos()); if (s.blockState().isAir() || s.blockState().getBlock() instanceof org.millenaire.block.mock.MockBlock) b.want.remove(q); else b.want.put(q, s.blockState()); }
                    if (first ? !BuildingPlacer.placeInstantly(l, p, o, Rotation.NONE) : !BuildingPlacer.placeUpgradeInstantly(l, p, o, Rotation.NONE)) b.error += " NOTPLACED " + p.id().getPath();
                    first = false;
                }
            } catch (Throwable e) { b.error += " ERROR " + e; }
            for (BlockPos q : List.copyOf(b.want.keySet())) l.updateNeighborsAt(q, l.getBlockState(q).getBlock());
        }
        return "placed " + now.size() + " of " + jobs().size();
    }

    static String check(ServerLevel l) throws Exception {
        StringBuilder out = new StringBuilder();
        for (Built b : now) {
            Map<String, Integer> gone = new TreeMap<>(), bad = new TreeMap<>(), drops = new TreeMap<>();
            for (var e : b.want.entrySet()) if (l.getBlockState(e.getKey()).isAir()) gone.merge(TestMod.id(e.getValue()) + (TestMod.id(l.getBlockState(e.getKey().below())).equals("minecraft:air") ? " over air" : " on " + TestMod.id(l.getBlockState(e.getKey().below()))), 1, Integer::sum);
            for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(b.box.minX, b.box.minY, b.box.minZ), BlockPos.containing(b.box.maxX, b.box.maxY, b.box.maxZ))) { String id = TestMod.id(l.getBlockState(q)); if (TestMod.DELETED.contains(id) || id.contains("mock_")) bad.merge(id, 1, Integer::sum); }
            for (ItemEntity it : l.getEntitiesOfClass(ItemEntity.class, b.box)) drops.merge(BuiltInRegistries.ITEM.getKey(it.getItem().getItem()).toString(), it.getItem().getCount(), Integer::sum);
            int bricked = 0; for (var e : b.want.entrySet()) if (TestMod.id(e.getValue()).equals("tfc:mud_bricks/loam")) bricked++;
            int falling = l.getEntitiesOfClass(FallingBlockEntity.class, b.box.inflate(0, 60, 0)).size();
            out.append(b.job.name()).append(" levels ").append(b.job.levels().size()).append(" blocks ").append(b.want.size()).append(" gone ").append(gone.values().stream().mapToInt(n -> n).sum()).append(gone.isEmpty() ? "" : " " + gone).append(bad.isEmpty() ? "" : " BAD " + bad).append(drops.isEmpty() ? "" : " DROPS " + drops).append(falling > 0 ? " FALLING " + falling : "").append(bricked > 0 ? " BRICKED " + bricked : "").append(b.error).append("\n");
        }
        Files.writeString(Path.of("every.txt"), out.toString(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        for (Built b : now) {
            for (var e : l.getEntities(null, b.box.inflate(3, 70, 3))) if (!(e instanceof net.minecraft.world.entity.player.Player)) e.discard();
            for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(b.box.minX, b.box.minY - 1, b.box.minZ), BlockPos.containing(b.box.maxX, b.box.maxY, b.box.maxZ))) if (!l.getBlockState(q).isAir()) { l.removeBlockEntity(q); l.setBlock(q, Blocks.AIR.defaultBlockState(), 2 | 16); }
        }
        return "checked " + now.size();
    }
}
