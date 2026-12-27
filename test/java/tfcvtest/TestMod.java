package tfcvtest;

import com.google.gson.*;
import com.mojang.brigadier.arguments.*;
import java.nio.file.*;
import java.util.*;
import net.dries007.tfc.common.blockentities.CropBlockEntity;
import net.dries007.tfc.common.blockentities.FarmlandBlockEntity;
import net.dries007.tfc.common.blocks.soil.FarmlandBlock;
import net.dries007.tfc.common.capabilities.food.FoodCapability;
import net.dries007.tfc.util.calendar.Calendars;
import net.dries007.tfc.util.climate.Climate;
import net.minecraft.commands.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;
import org.millenaire.building.*;
import org.millenaire.commerce.*;
import org.millenaire.culture.*;
import org.millenaire.entity.MillVillager;
import org.millenaire.item.*;
import org.millenaire.village.*;
import org.millenaire.entity.VillagerInventory;

@Mod("tfcvtest")
public class TestMod {
    static final Set<String> DELETED = new HashSet<>();
    static final Map<BlockPos, BlockState> SNAP = new HashMap<>();

    public TestMod() {
        MinecraftForge.EVENT_BUS.addListener(this::commands);
        MinecraftForge.EVENT_BUS.addListener(this::watch);
        MinecraftForge.EVENT_BUS.addListener(this::hurry);
    }

    static void deleted() {
        DELETED.clear();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(Path.of("config/reliable_remover"), "*.json")) {
            for (Path p : ds) collect(JsonParser.parseString(Files.readString(p)));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    static void collect(JsonElement e) {
        if (e.isJsonArray()) e.getAsJsonArray().forEach(TestMod::collect);
        else if (e.isJsonObject()) e.getAsJsonObject().entrySet().forEach(x -> collect(x.getValue()));
        else if (e.isJsonPrimitive()) DELETED.add(e.getAsString());
    }

    void commands(RegisterCommandsEvent ev) {
        var root = Commands.literal("tfcv").requires(s -> s.hasPermission(2));
        root.then(Commands.literal("data").executes(c -> say(c.getSource(), data())));
        root.then(Commands.literal("audit").executes(c -> say(c.getSource(), audit(c.getSource().getLevel()))));
        root.then(Commands.literal("farm").executes(c -> say(c.getSource(), farm(c.getSource().getLevel()))));
        root.then(Commands.literal("stock").executes(c -> say(c.getSource(), stock(c.getSource().getLevel()))));
        root.then(Commands.literal("integrity").executes(c -> { String r = integrity(c.getSource().getLevel()); try { Files.writeString(Path.of("integrity.txt"), r); } catch (Exception e) { } return say(c.getSource(), r); }));
        root.then(Commands.literal("herd").executes(c -> say(c.getSource(), herd(c.getSource().getLevel()))));
        root.then(Commands.literal("trade").executes(c -> { String r; try { r = trade(c.getSource().getLevel()); } catch (Throwable e) { java.io.StringWriter w = new java.io.StringWriter(); e.printStackTrace(new java.io.PrintWriter(w)); r = w.toString(); } return say(c.getSource(), r); }));
        root.then(Commands.literal("files").executes(c -> { String r; try { r = files(); } catch (Exception e) { r = e.toString(); } return say(c.getSource(), r); }));
        root.then(Commands.literal("feed").executes(c -> {
            ServerLevel l = c.getSource().getLevel(); int n = 0;
            for (Village v : villages(l)) for (BuildingInstance b : v.getBuildings()) if (b.getInventory() != null && !b.getPointsByType("animalSpawn").isEmpty()) {
                for (String s : new String[]{"tfc:food/wheat", "tfc:seeds/wheat", "tfc:food/carrot"}) b.getInventory().add(l, of(s, 1).getItem(), 64); n++;
            }
            return say(c.getSource(), "stocked " + n);
        }));
        root.then(Commands.literal("first").executes(c -> { String r; try { r = first(); Files.writeString(Path.of("first.txt"), r); } catch (Exception e) { r = e.toString(); } return say(c.getSource(), r); }));
        root.then(Commands.literal("diff").then(Commands.argument("plan", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(c -> say(c.getSource(), diff(c.getSource().getLevel(), com.mojang.brigadier.arguments.StringArgumentType.getString(c, "plan"))))));
        root.then(Commands.literal("every").then(Commands.literal("place").then(Commands.argument("n", IntegerArgumentType.integer()).executes(c -> { deleted(); return say(c.getSource(), Every.place(c.getSource().getLevel(), IntegerArgumentType.getInteger(c, "n"))); })))
            .then(Commands.literal("check").executes(c -> { String r; try { r = Every.check(c.getSource().getLevel()); } catch (Exception e) { r = e.toString(); } return say(c.getSource(), r); })));
        root.then(Commands.literal("paths").executes(c -> { String r; try { r = paths(); } catch (Exception e) { r = e.toString(); } return say(c.getSource(), r); }));
        root.then(Commands.literal("fast").executes(c -> { FAST = !FAST; return say(c.getSource(), "fast " + FAST + " tick " + c.getSource().getServer().getTickCount()); }));
        root.then(Commands.literal("deliver").executes(c -> { String r; try { r = deliver(c.getSource().getLevel()); } catch (Throwable e) { r = "ERROR " + e; } return say(c.getSource(), r); }));
        root.then(Commands.literal("grown").executes(c -> say(c.getSource(), grown(c.getSource().getLevel()))));
        root.then(Commands.literal("foods").executes(c -> { var v = org.millenaire.config.VillagerConfig.get("default"); return say(c.getSource(), "growth " + names(v.getFoodGrowth()) + "\nbirths " + names(v.getFoodConception())); }));
        root.then(Commands.literal("setting").executes(c -> say(c.getSource(), "navDriver " + org.millenaire.config.MillenaireServerConfig.SERVER.navDriver.get() + " own jobs " + org.millenaire.Millenaire.getGoalRegistry().getGatheringGoals().stream().filter(g -> g.getGatheringType().id().getPath().startsWith("cottage_")).count() + " sugar cane " + org.millenaire.Millenaire.getGoalRegistry().get(new ResourceLocation("millenaire:plant_sugar_cane")).getClass().getSimpleName())));
        root.then(Commands.literal("supply").executes(c -> say(c.getSource(), supply(c.getSource().getLevel()))));
        root.then(Commands.literal("sow").then(Commands.argument("x", IntegerArgumentType.integer()).then(Commands.argument("z", IntegerArgumentType.integer()).executes(c -> {
            ServerLevel l = c.getSource().getLevel(); int x = IntegerArgumentType.getInteger(c, "x"), z = IntegerArgumentType.getInteger(c, "z");
            BlockPos s = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            StringBuilder b = new StringBuilder(Calendars.SERVER.getCalendarMonthOfYear() + String.format(" T now %.0f, +8d %.0f, +16d %.0f, +24d %.0f:", Climate.getTemperature(l, s), t(l, s, 8), t(l, s, 16), t(l, s, 24)));
            for (String k : new String[]{"wheat", "carrot"}) b.append(" ").append(k).append(tfcvillages.Farming.sowable(l, BuiltInRegistries.BLOCK.get(new ResourceLocation("tfc:crop/" + k)), List.of(s)).isEmpty() ? " wait" : " sow");
            return say(c.getSource(), b.toString());
        }))));
        root.then(Commands.literal("eat").executes(c -> {
            ServerLevel l = c.getSource().getLevel(); var p = l.getServer().getPlayerList().getPlayers().get(0); StringBuilder b = new StringBuilder(p.getFoodData().getClass().getSimpleName()); int ok = 0, no = 0;
            for (Item i : BuiltInRegistries.ITEM) if (i instanceof MillFoodItem) {
                var fd = (net.dries007.tfc.common.capabilities.food.TFCFoodData) p.getFoodData(); fd.setFoodLevel(5); fd.setThirst(20); float t0 = fd.getThirst(); p.removeAllEffects();
                ItemStack s = new ItemStack(i); i.finishUsingItem(s, l, p); p.removeAllEffects();
                boolean good = fd.getFoodLevel() > 5 || fd.getThirst() > t0; if (good) ok++; else { no++; b.append(" NOTHING:").append(BuiltInRegistries.ITEM.getKey(i)); }
            }
            return say(c.getSource(), b + " feeds " + ok + " nothing " + no);
        }));
        root.then(Commands.literal("people").executes(c -> {
            StringBuilder b = new StringBuilder(); ServerLevel l = c.getSource().getLevel();
            for (Village v : villages(l)) {
                var tp = v.getTerraformProject();
                b.append(v.getVillageName()).append(" terraform ").append(tp == null ? "none" : tp.status() + " " + tp.doneOps() + "/" + tp.totalOps() + " verified " + tp.verified()).append("\n");
                for (Entity e : l.getAllEntities()) if (e instanceof MillVillager m && v.getVillagerRecords().containsKey(m.getUUID()))
                    b.append("  ").append(m.getVillagerTypeId().getPath()).append(" @").append(m.blockPosition().toShortString()).append(" ").append(goal(m)).append("\n");
            }
            return say(c.getSource(), b.toString());
        }));
        root.then(Commands.literal("shop").executes(c -> {
            ServerLevel l = c.getSource().getLevel(); var p = l.getServer().getPlayerList().getPlayers().get(0);
            for (Village v : villages(l)) {
                BuildingInstance b = v.getTownhall(); if (b == null || b.getInventory() == null) continue;
                ShopProfile sp = ShopProfileLoader.getProfile(v.getCultureId(), ModCultures.getBuildingPlan(b.getPlanId()).shopId()); if (sp == null) continue;
                var goods = TradeGoodsLoader.getGoods(v.getCultureId()); BlockPos at = p.blockPosition();
                p.getInventory().add(of("tfc:rock/cobble/basalt", 32)); p.getInventory().add(of("tfc:food/wheat", 16)); MoneyHelper.addDeniers(p.getInventory(), 500, p);
                TradeMenu pre = new TradeMenu(0, p.getInventory(), v, b, sp, goods, at);
                net.minecraftforge.network.NetworkHooks.openScreen(p, new net.minecraft.world.SimpleMenuProvider((id, inv, x) -> new TradeMenu(id, inv, v, b, sp, goods, at), Component.literal("Shop")), pre::writeToBuffer);
                return say(c.getSource(), "opened");
            }
            return say(c.getSource(), "none");
        }));
        root.then(Commands.literal("chain").executes(c -> { String r; try { r = chain(c.getSource().getLevel()); Files.writeString(Path.of("chain.txt"), r); } catch (Exception e) { r = e.toString(); } return say(c.getSource(), r.length() + " written " + r.substring(0, Math.min(200, r.length()))); }));
        root.then(Commands.literal("trees").then(Commands.argument("x", IntegerArgumentType.integer()).then(Commands.argument("z", IntegerArgumentType.integer()).executes(c -> say(c.getSource(), trees(c.getSource().getLevel(), IntegerArgumentType.getInteger(c, "x"), IntegerArgumentType.getInteger(c, "z")))))));
        War.register(root);
        root.then(Commands.literal("fly").then(Commands.argument("path", StringArgumentType.greedyString()).executes(c -> { String[] s = StringArgumentType.getString(c, "path").split(" "); War.STAY = false; FLY = new Fly(c.getSource().getServer().overworld(), Integer.parseInt(s[0]), Integer.parseInt(s[1]), Integer.parseInt(s[2]), Integer.parseInt(s[3]), Double.parseDouble(s[4]), Integer.parseInt(s[5])); return say(c.getSource(), "flying"); })));
        root.then(Commands.literal("flight").executes(c -> say(c.getSource(), FLY == null ? "not flying" : FLY.toString())));
        root.then(Commands.literal("watch").executes(c -> { WATCH = !WATCH; return say(c.getSource(), "watch " + WATCH); }));
        root.then(Commands.literal("seen").executes(c -> { StringBuilder b = new StringBuilder(); SEEN.forEach((k, v) -> b.append(k).append(" ").append(v).append("\n")); try { Files.writeString(Path.of("seen.txt"), b.toString()); } catch (Exception e) { } return say(c.getSource(), "goal samples " + SEEN.size()); }));
        root.then(Commands.literal("load").executes(c -> { StringBuilder b = new StringBuilder(); int n = 0; for (String s : new String[]{"org.millenaire.Millenaire","org.millenaire.goal.gathering.GatheringTypeLoader","org.millenaire.config.MillenaireServerConfig","org.millenaire.goal.gathering.GatheringGoal","org.millenaire.building.GoodAvailabilityHelper","org.millenaire.building.TemplateLoader","org.millenaire.building.HearthTemplateSanitizer","org.millenaire.goal.gathering.handler.ShearingHandler","org.millenaire.goal.gathering.handler.CocoaPlantingHandler","org.millenaire.block.AppleTreeSaplingBlock","org.millenaire.block.BlockGrapeVine","org.millenaire.block.BlockMillCrops","org.millenaire.block.OliveTreeSaplingBlock","org.millenaire.block.PistachioTreeSaplingBlock","org.millenaire.block.mock.MockSoilBlock","org.millenaire.building.BuildingCostCalculator","org.millenaire.building.BuildingInventory","org.millenaire.building.placement.BlockPlacementEngine","org.millenaire.commerce.TradeGood","org.millenaire.commerce.TradeMenu","org.millenaire.content.Resource$ClasspathResource","org.millenaire.content.Resource$FileResource","org.millenaire.entity.VillagerInventory","org.millenaire.goal.gathering.GatheringTask","org.millenaire.goal.gathering.handler.AbstractGatheringHandler","org.millenaire.goal.gathering.handler.BreedingHandler","org.millenaire.goal.gathering.handler.ChoppingHandler","org.millenaire.goal.gathering.handler.CocoaHarvestingHandler","org.millenaire.goal.gathering.handler.CraftingHandler","org.millenaire.goal.gathering.handler.FishingHandler","org.millenaire.goal.gathering.handler.FishingInuitHandler","org.millenaire.goal.gathering.handler.FlowerPlantingHandler","org.millenaire.goal.gathering.handler.HarvestingHandler","org.millenaire.goal.gathering.handler.PlantingHandler","org.millenaire.goal.gathering.handler.SaplingPlantingHandler","org.millenaire.goal.gathering.handler.ShearingHandler","org.millenaire.goal.gathering.handler.SlaughterHandler","org.millenaire.goal.gathering.handler.SmeltingHandler","org.millenaire.goal.impl.BuildGoal","org.millenaire.goal.impl.BuildGoal$BuildTask","org.millenaire.goal.impl.BuildPathGoal","org.millenaire.goal.impl.BuildPathGoal$Task","org.millenaire.goal.impl.ClearOldPathGoal","org.millenaire.goal.impl.ClearOldPathGoal$Task","org.millenaire.goal.impl.TerraformGoal","org.millenaire.goal.impl.TerraformGoal$Task","org.millenaire.goal.impl.WalkAndWaitTask","org.millenaire.item.BrickMouldItem","org.millenaire.item.MillFoodItem","org.millenaire.item.UluItem","org.millenaire.village.NightActionHelper","org.millenaire.village.PlacementSignHelper","org.millenaire.village.VillageEnvironmentHelper","org.millenaire.village.VillageTerraformManager","org.millenaire.village.panel.PanelPlacer","org.millenaire.village.path.PathBlockPlacer","org.millenaire.village.path.VillagePathManager","org.millenaire.world.AbstractTreeGenerator","org.millenaire.world.BuildingPlacer","org.millenaire.world.MockBlockProcessor","org.millenaire.world.SiteValidator","org.millenaire.world.TerraformJobCompiler","org.millenaire.world.TerrainPreparer","org.millenaire.world.VillageSpawner","org.millenaire.world.VillageTerrainMap"}) try { Class.forName(s); n++; } catch (Throwable e) { b.append("\n").append(s).append(" ").append(e).append(" / ").append(e.getCause()); } return say(c.getSource(), "hooked classes loaded " + n + b); }));
        root.then(Commands.literal("crops").then(Commands.argument("x", IntegerArgumentType.integer()).then(Commands.argument("z", IntegerArgumentType.integer()).executes(c -> {
            ServerLevel l = c.getSource().getLevel(); int x = IntegerArgumentType.getInteger(c, "x"), z = IntegerArgumentType.getInteger(c, "z");
            BlockPos s = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            StringBuilder b = new StringBuilder(String.format("%s water %d T %.0f/%.0f/%.0f:", Calendars.SERVER.getCalendarMonthOfYear(), FarmlandBlock.getHydration(l, s), Climate.getTemperature(l, s), t(l, s, 12), t(l, s, 24)));
            for (String k : new String[]{"wheat", "carrot", "potato", "sugarcane"}) { Block ch = tfcvillages.Farming.choose(l, tfcvillages.Bridge.find("tfc:crop/" + k), s); b.append(" ").append(k).append("->").append(ch == null ? "wait" : BuiltInRegistries.BLOCK.getKey(ch).getPath().substring(5)); }
            return say(c.getSource(), b.toString());
        }))));
        root.then(Commands.literal("grain").executes(c -> say(c.getSource(), grain(c.getSource().getLevel()))));
        root.then(Commands.literal("bench").then(Commands.argument("culture", StringArgumentType.string()).executes(c -> { String r; try { deleted(); r = Bench.run(c.getSource().getLevel(), StringArgumentType.getString(c, "culture")); } catch (Throwable e) { r = e.toString(); } return say(c.getSource(), r); })));
        root.then(Commands.literal("snap").executes(c -> say(c.getSource(), snap(c.getSource().getLevel()))));
        root.then(Commands.literal("changed").executes(c -> say(c.getSource(), changed(c.getSource().getLevel()))));
        root.then(Commands.literal("days").then(Commands.argument("n", DoubleArgumentType.doubleArg()).executes(c -> {
            Calendars.SERVER.setTimeFromCalendarTime(Calendars.SERVER.getCalendarTicks() + (long) (24000 * DoubleArgumentType.getDouble(c, "n")));
            return say(c.getSource(), "calendar " + Calendars.SERVER.getCalendarTicks() / 24000.0);
        })));
        root.then(Commands.literal("site").then(Commands.argument("x", IntegerArgumentType.integer()).then(Commands.argument("z", IntegerArgumentType.integer())
            .executes(c -> say(c.getSource(), site(c.getSource().getLevel(), IntegerArgumentType.getInteger(c, "x"), IntegerArgumentType.getInteger(c, "z")))))));
        ev.getDispatcher().register(root);
    }

    static int say(CommandSourceStack s, String t) {
        s.sendSuccess(() -> Component.literal(t), false);
        return 1;
    }

    static String site(ServerLevel l, int x, int z) {
        int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos p = new BlockPos(x, y, z);
        StringBuilder b = new StringBuilder("y=" + y + " biome=" + l.getBiome(p).unwrapKey().map(k -> k.location().toString()).orElse("?")
            + " ground=" + id(l.getBlockState(p.below())) + " water=" + FarmlandBlock.getHydration(l, p.below()) + " avgT=" + Climate.getAverageTemperature(l, p) + " T:");
        for (int d = 0; d <= 96; d += 8) b.append(String.format(" %.0f", Climate.getTemperature(l, p, Calendars.SERVER, Calendars.SERVER.getCalendarTicks() + d * 24000L)));
        return b.toString();
    }

    static String id(BlockState s) {
        return BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString();
    }

    static void check(Map<String, Set<String>> bad, String id, String where) {
        if (id == null || id.startsWith("#") || id.equals("millenaire:anywood_log")) return;
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null || !BuiltInRegistries.ITEM.containsKey(rl) && !BuiltInRegistries.BLOCK.containsKey(rl)) bad.computeIfAbsent("UNKNOWN " + id, k -> new TreeSet<>()).add(where);
        else if (DELETED.contains(id)) bad.computeIfAbsent("DELETED " + id, k -> new TreeSet<>()).add(where);
    }

    static String data() {
        deleted();
        Map<String, Set<String>> bad = new TreeMap<>();
        int n = 0;
        for (var c : ModCultures.getAllCultures().keySet()) for (TradeGood g : Optional.ofNullable(TradeGoodsLoader.getGoods(c)).orElse(List.of())) { check(bad, g.item(), "trade " + c.getPath()); n++; }
        for (var e : ModCultures.getAllBuildingPlanSets().values()) for (var v : e.variants().values()) for (var lv : v) for (var k : lv.requiredResources().keySet()) { check(bad, k.toString(), "cost " + e.id()); n++; }
        for (var t : ModCultures.getAllVillagerTypes().values()) {
            String w = "villager " + t.id();
            t.initialInventory().keySet().forEach(k -> check(bad, k.toString(), w));
            t.requiredGoods().keySet().forEach(k -> check(bad, k, w));
            t.bringBackHomeGoods().forEach(k -> check(bad, k, w));
            t.collectGoods().forEach(k -> check(bad, k, w));
            t.foreignMerchantStock().keySet().forEach(k -> check(bad, k.toString(), w));
            n++;
        }
        StringBuilder b = new StringBuilder("checked " + n + " deletedList " + DELETED.size() + " problems " + bad.size());
        bad.forEach((k, v) -> b.append("\n").append(k).append(" x").append(v.size()).append(" e.g. ").append(v.stream().limit(3).toList()));
        return b.toString();
    }

    static Collection<Village> villages(ServerLevel l) {
        return VillageSavedData.get(l).getVillageManager().getAllVillages();
    }

    interface Visit { void at(BlockPos p, BlockState s, BuildingInstance b); }

    static void each(ServerLevel l, Village v, Visit f) {
        Set<BlockPos> seen = new HashSet<>();
        for (BuildingInstance b : v.getBuildings()) {
            BuildingPlan p = ModCultures.getBuildingPlan(b.getPlanId());
            b.containsPos(b.getOrigin());
            int h = p == null ? 20 : p.height(), g = p == null ? 5 : p.groundLevel();
            for (BlockPos q : BlockPos.betweenClosed(b.getOrigin().getX() + b.getCachedMinX(), b.getOrigin().getY() - 6, b.getOrigin().getZ() + b.getCachedMinZ(), b.getOrigin().getX() + b.getCachedMaxX(), b.getOrigin().getY() + h + 2, b.getOrigin().getZ() + b.getCachedMaxZ()))
                if (l.isLoaded(q) && seen.add(q.immutable())) f.at(q.immutable(), l.getBlockState(q), b);
        }
    }

    static String audit(ServerLevel l) {
        deleted();
        StringBuilder out = new StringBuilder();
        for (Village v : villages(l)) {
            Map<String, Integer> del = new TreeMap<>(), van = new TreeMap<>(), tfc = new TreeMap<>(), items = new TreeMap<>();
            int[] tot = new int[1];
            each(l, v, (p, s, b) -> {
                if (s.isAir()) return;
                tot[0]++;
                String id = id(s);
                if (DELETED.contains(id)) del.merge(id + " @" + b.getPlanId().getPath(), 1, Integer::sum);
                else if (id.startsWith("minecraft:")) van.merge(id, 1, Integer::sum);
                else tfc.merge(id, 1, Integer::sum);
            });
            long op = v.getBuildings().stream().filter(BuildingInstance::isOperational).count();
            for (BuildingInstance b : v.getBuildings()) if (b.getInventory() != null) for (var e : b.getInventory().scanChests(l).entrySet()) {
                String id = BuiltInRegistries.ITEM.getKey(e.getKey()).toString();
                if (DELETED.contains(id)) items.merge("chest " + id, e.getValue(), Integer::sum);
            }
            int people = 0;
            for (Entity e : l.getAllEntities()) {
                if (e instanceof MillVillager m) { people++; for (var x : m.getInventory().getAll().entrySet()) { String id = BuiltInRegistries.ITEM.getKey(x.getKey()).toString(); if (DELETED.contains(id)) items.merge("carried " + id, x.getValue(), Integer::sum); } }
                if (e instanceof ItemEntity m && DELETED.contains(BuiltInRegistries.ITEM.getKey(m.getItem().getItem()).toString())) items.merge("dropped " + BuiltInRegistries.ITEM.getKey(m.getItem().getItem()), m.getItem().getCount(), Integer::sum);
                if (e instanceof FallingBlockEntity f) items.merge("FALLING " + id(f.getBlockState()), 1, Integer::sum);
            }
            out.append(v.getVillageTypeId()).append(" buildings ").append(v.getBuildings().size()).append(" done ").append(op).append(" people ").append(people).append(" blocks ").append(tot[0])
                .append("\n DELETED BLOCKS ").append(del).append("\n DELETED ITEMS/FALLING ").append(items).append("\n other vanilla ").append(top(van, 40)).append("\n modded ").append(top(tfc, 45)).append("\n");
        }
        return out.toString();
    }

    static String top(Map<String, Integer> m, int n) {
        return m.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(n).toList().toString();
    }

    static String farm(ServerLevel l) {
        StringBuilder out = new StringBuilder("day " + Calendars.SERVER.getCalendarTicks() / 24000 + " " + Calendars.SERVER.getCalendarMonthOfYear());
        for (Village v : villages(l)) for (BuildingInstance b : v.getBuildings()) {
            List<BlockPos> soils = b.getSoilPositions();
            if (soils.isEmpty() || !b.isOperational() || !l.isLoaded(b.getOrigin())) continue;
            Map<String, Integer> c = new TreeMap<>();
            float yield = 0, growth = 0, p = 0; int n = 0, f = 0;
            for (BlockPos s : soils) {
                BlockState up = l.getBlockState(s.above());
                c.merge(id(l.getBlockState(s)) + " > " + up.toString().replace("Block", ""), 1, Integer::sum);
                if (l.getBlockEntity(s.above()) instanceof CropBlockEntity e) { yield += e.getYield(); growth += e.getGrowth(); n++; }
                if (l.getBlockEntity(s) instanceof FarmlandBlockEntity e) { p += e.getNutrient(FarmlandBlockEntity.NutrientType.PHOSPHOROUS); f++; }
            }
            out.append("\n").append(b.getPlanId().getPath()).append(" ").append(b.getOrigin().toShortString()).append(" water ").append(FarmlandBlock.getHydration(l, soils.get(0)))
                .append(String.format(" T %.1f growth %.2f yield %.2f P %.2f ", Climate.getTemperature(l, soils.get(0)), n == 0 ? 0 : growth / n, n == 0 ? 0 : yield / n, f == 0 ? 0 : p / f)).append(top(c, 8));
        }
        return out.toString();
    }

    static String stock(ServerLevel l) {
        StringBuilder out = new StringBuilder();
        for (Village v : villages(l)) {
            Map<String, Integer> all = new TreeMap<>(), held = new TreeMap<>(), goals = new TreeMap<>();
            for (BuildingInstance b : v.getBuildings()) if (b.getInventory() != null) b.getInventory().scanChests(l).forEach((k, n) -> all.merge(BuiltInRegistries.ITEM.getKey(k).toString(), n, Integer::sum));
            if (v.getTownhall() == null || !l.isLoaded(v.getTownhall().getOrigin())) continue;
            for (Entity e : l.getAllEntities()) if (e instanceof MillVillager m && v.getVillagerRecords().containsKey(m.getUUID())) m.getInventory().getAll().forEach((k, n) -> held.merge(BuiltInRegistries.ITEM.getKey(k).toString(), n, Integer::sum));
            out.append(v.getVillageTypeId()).append("\n chests ").append(top(all, 60)).append("\n carried ").append(top(held, 40)).append("\n project ").append(v.getPendingProject());
            for (BuildingInstance b : v.getBuildings()) if (!b.isOperational() || b.isBeingBuilt()) out.append("\n building ").append(b.getPlanId().getPath()).append(" ").append(b.getStatus()).append(b.getConstructionTask() == null ? "" : String.format(" %.0f%%", b.getConstructionTask().progress() * 100));
        }
        return out.toString();
    }

    /** Every block of every finished building against its blueprint. */
    static String integrity(ServerLevel l) {
        StringBuilder out = new StringBuilder();
        for (Village v : villages(l)) {
            Map<String, Integer> wrong = new TreeMap<>(), where = new TreeMap<>();
            int total = 0, missing = 0;
            List<String> spots = new ArrayList<>();
            for (BuildingInstance b : v.getBuildings()) {
                if (!b.isOperational() || b.isBeingBuilt()) continue;
                if (b.getConstructionTask() != null && !b.getConstructionTask().isComplete()) { out.append("(upgrading ").append(b.getPlanId().getPath()).append(") "); continue; }
                BuildingPlan plan = ModCultures.getBuildingPlan(b.getPlanId());
                if (plan == null) continue;
                Map<BlockPos, BlockState> want = new HashMap<>();
                for (PlacementStep s : org.millenaire.world.BuildingPlacer.compilePlacementSteps(l, plan, BlockPos.ZERO.offset(0, 400, 0), b.getRotation())) want.put(b.getOrigin().offset(s.relativePos()), s.blockState());
                for (var e : want.entrySet()) {
                    BlockState w = e.getValue(), got = l.getBlockState(e.getKey());
                    if (w.isAir() || w.getBlock() instanceof org.millenaire.block.mock.MockBlock) continue;
                    total++;
                    if (got.isAir()) { missing++; wrong.merge(id(w), 1, Integer::sum); where.merge(b.getPlanId().getPath(), 1, Integer::sum); if (spots.size() < 14 && wrong.get(id(w)) < 5) spots.add(id(w) + "@" + e.getKey().toShortString() + " on " + id(l.getBlockState(e.getKey().below())) + " in " + b.getPlanId().getPath()); }
                }
            }
            out.append(v.getVillageTypeId()).append(" blueprint blocks ").append(total).append(" now air ").append(missing).append(" ").append(top(wrong, 20)).append(" ").append(top(where, 15)).append(" ").append(spots).append("\n");
        }
        return out.toString();
    }

    static void call(TradeMenu m, String name, net.minecraft.world.entity.player.Player p, TradeGood g, int n) throws Exception {
        var f = TradeMenu.class.getDeclaredMethod(name, net.minecraft.world.entity.player.Player.class, TradeGood.class, int.class);
        f.setAccessible(true);
        f.invoke(m, p, g, n);
    }

    static ItemStack of(String id, int n) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(new ResourceLocation(id)).orElseThrow(() -> new RuntimeException("no item " + id)), n);
    }

    static long date(ItemStack s) {
        var f = FoodCapability.get(s);
        return f == null ? -99 : f.getCreationDate();
    }

    static String trade(ServerLevel l) throws Exception {
        deleted();
        var p = l.getServer().getPlayerList().getPlayers().get(0);
        var inv = p.getInventory();
        StringBuilder out = new StringBuilder();
        int bought = 0, sold = 0, shops = 0;
        List<String> fails = new ArrayList<>();
        long now = Calendars.SERVER.getTicks();
        for (Village v : villages(l)) for (BuildingInstance b : v.getBuildings()) {
            BuildingPlan plan = ModCultures.getBuildingPlan(b.getPlanId());
            if (plan == null || plan.shopId() == null || b.getInventory() == null || !b.isOperational()) continue;
            if (!l.isLoaded(b.getOrigin())) { out.append("(not loaded: ").append(v.getVillageTypeId().getPath()).append(") "); continue; }
            ShopProfile sp = ShopProfileLoader.getProfile(v.getCultureId(), plan.shopId());
            if (sp == null) continue;
            shops++;
            v.adjustReputation(l, p.getUUID(), 1000000);
            List<TradeGood> goods = TradeGoodsLoader.getGoods(v.getCultureId());
            TradeMenu m = new TradeMenu(0, inv, v, b, sp, goods, b.getOrigin());
            for (TradeGood g : goods) {
                String w = v.getCultureId().getPath() + "/" + plan.shopId() + ":" + g.id();
                if (sp.sells().contains(g.id()) && GoodAvailabilityHelper.canSell(v, g)) {
                    inv.clearContent();
                    MoneyHelper.addDeniers(inv, 60000, p);
                    Item it = g.resolveItem();
                    if (it == null) { fails.add("unresolved " + w); continue; }
                    b.getInventory().add(l, it, 200);
                    call(m, "executeBuy", p, g, 2);
                    int got = 0;
                    for (int i = 0; i < inv.getContainerSize(); i++) {
                        ItemStack s = inv.getItem(i);
                        if (s.getItem() == it) got += s.getCount();
                        if (!s.isEmpty() && DELETED.contains(BuiltInRegistries.ITEM.getKey(s.getItem()).toString())) fails.add("DELETED item bought " + w);
                    }
                    if (got != 2) fails.add("buy got " + got + " " + w); else bought++;
                    b.getInventory().remove(l, it, 200);
                }
                if ((sp.buys().contains(g.id()) || sp.buysOptional().contains(g.id())) && GoodAvailabilityHelper.canBuy(v, g) && !g.isTag()) {
                    inv.clearContent();
                    Item it = g.resolveItem();
                    if (it == null) { fails.add("unresolved " + w); continue; }
                    inv.setItem(0, new ItemStack(it, 2));
                    call(m, "executeSell", p, g, 2);
                    if (!(inv.getItem(0).isEmpty() || inv.getItem(0).getItem() != it)) fails.add("sell refused " + w); else sold++;
                    b.getInventory().remove(l, it, 2);
                }
            }
        }
        out.append("shops ").append(shops).append(" bought ").append(bought).append(" sold ").append(sold).append(" fails ").append(fails.size()).append(" ").append(fails.stream().limit(25).toList());
        // special cases at a town hall
        for (Village v : villages(l)) {
            BuildingInstance th = v.getTownhall();
            if (th == null || th.getInventory() == null) continue;
            BuildingInventory bi = th.getInventory();
            ShopProfile sp = ShopProfileLoader.getProfile(v.getCultureId(), ModCultures.getBuildingPlan(th.getPlanId()).shopId());
            List<TradeGood> goods = TradeGoodsLoader.getGoods(v.getCultureId());
            TradeMenu m = new TradeMenu(0, inv, v, th, sp, goods, th.getOrigin());
            TradeGood cobble = TradeGoodsLoader.getGoodById(v.getCultureId(), "cobblestone"), bread = goods.stream().filter(g -> g.item().equals("tfc:food/wheat_bread")).findFirst().orElse(null);
            if (cobble != null) {
                Item c = cobble.resolveItem();
                int before = bi.scanChests(l).getOrDefault(c, 0);
                inv.clearContent();
                inv.setItem(0, of("tfc:rock/cobble/granite", 16)); inv.setItem(1, of("tfc:rock/cobble/basalt", 16)); inv.setItem(2, of("tfc:rock/cobble/granite_stairs", 4));
                call(m, "executeSell", p, cobble, 64);
                out.append("\ncobble any rock: stored +").append(bi.scanChests(l).getOrDefault(c, 0) - before).append(" (want 32), stairs left ").append(inv.countItem(of("tfc:rock/cobble/granite_stairs", 1).getItem())).append(" (want 4), paid ").append(MoneyHelper.getTotalDeniers(inv));
                bi.remove(l, c, 32);
            }
            if (bread != null) {
                Item br = bread.resolveItem();
                bi.remove(l, br, 9999);
                inv.clearContent();
                inv.setItem(0, FoodCapability.setRotten(of("tfc:food/wheat_bread", 5)));
                call(m, "executeSell", p, bread, 5);
                out.append("\nrotten bread: kept by player ").append(inv.countItem(br)).append(" (want 5), stored ").append(bi.scanChests(l).getOrDefault(br, 0)).append(" (want 0)");
                inv.clearContent();
                ItemStack old = of("tfc:food/wheat_bread", 5);
                long oldDate = FoodCapability.getRoundedCreationDate(now - 24000);
                FoodCapability.setCreationDate(old, oldDate);
                inv.setItem(0, old);
                boolean rot = FoodCapability.isRotten(old);
                call(m, "executeSell", p, bread, 5);
                long stored = -1;
                for (BlockPos cp : bi.getChestPositions()) if (l.getBlockEntity(cp) instanceof net.minecraft.world.Container ch) for (int i = 0; i < ch.getContainerSize(); i++) if (ch.getItem(i).is(br)) stored = date(ch.getItem(i));
                inv.clearContent();
                MoneyHelper.addDeniers(inv, 60000, p);
                call(m, "executeBuy", p, bread, 5);
                long back = -1; int n = 0;
                for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(br)) { back = date(inv.getItem(i)); n += inv.getItem(i).getCount(); }
                out.append("\naged bread (rotten=").append(rot).append("): made ").append(oldDate).append(" stored as ").append(stored).append(" bought back ").append(n).append(" as ").append(back).append(" now ").append(now);
                // food left in a chest until it rots
                bi.add(l, br, 8);
                for (BlockPos cp : bi.getChestPositions()) if (l.getBlockEntity(cp) instanceof net.minecraft.world.Container ch) for (int i = 0; i < ch.getContainerSize(); i++) if (ch.getItem(i).is(br)) FoodCapability.setRotten(ch.getItem(i));
                bi.invalidateCache();
                out.append("\nrotten in chest: counted ").append(bi.getCount(l, br)).append(" (want 0), taken ").append(bi.remove(l, br, 8)).append(" (want 0)");
            } else out.append("\nno bread good here");
        }
        inv.clearContent();
        return out.toString();
    }

    /** Every data file, as Millenaire will see it. */
    static String files() throws Exception {
        deleted();
        Map<String, Set<String>> bad = new TreeMap<>();
        int[] n = new int[1];
        for (String root : new String[]{"millenaire", "millenaire-custom"}) try (var s = Files.walk(Path.of(root))) {
            for (Path p : (Iterable<Path>) s.filter(x -> x.toString().endsWith(".json"))::iterator) {
                String rel = p.toString().replace('\\', '/');
                if (rel.contains("tool_categories") || rel.contains("/_") || rel.contains("_manifest")) continue;
                n[0]++;
                JsonElement e = JsonParser.parseReader(new java.io.InputStreamReader(tfcvillages.JsonTranslate.translate(rel, Files.newInputStream(p)), java.nio.charset.StandardCharsets.UTF_8));
                scan(e, bad, rel);
            }
        }
        StringBuilder b = new StringBuilder("files " + n[0] + " with deleted ids " + bad.size());
        bad.forEach((k, v) -> b.append("\n").append(k).append(" x").append(v.size()).append(" ").append(v.stream().limit(2).toList()));
        return b.toString();
    }

    static void scan(JsonElement e, Map<String, Set<String>> bad, String where) {
        if (e.isJsonArray()) e.getAsJsonArray().forEach(x -> scan(x, bad, where));
        else if (e.isJsonObject()) e.getAsJsonObject().entrySet().forEach(x -> { if (DELETED.contains(x.getKey())) bad.computeIfAbsent(x.getKey(), k -> new TreeSet<>()).add(where); scan(x.getValue(), bad, where); });
        else if (e.isJsonPrimitive() && DELETED.contains(e.getAsString())) bad.computeIfAbsent(e.getAsString(), k -> new TreeSet<>()).add(where);
    }

    static String goal(MillVillager m) {
        var s = m.getGoalScheduler();
        return s == null ? "no scheduler" : (s.getCurrentGoal() == null ? "idle" : s.getCurrentGoal().id().getPath()) + (m.isChild() ? " (child)" : "") + " goals " + ModCultures.getVillagerType(m.getVillagerTypeId()).goals().stream().map(ResourceLocation::getPath).filter(x -> x.contains("build")).toList();
    }

    static boolean WATCH;
    static final Map<String, Integer> SEEN = new TreeMap<>();

    static boolean FAST; static java.lang.reflect.Field NEXT;

    static Fly FLY;
    /** A player's surroundings without a player's client: moves along a line and loads the circle around it, nearest chunks first, a few at a time, like the game does. */
    static final class Fly {
        static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> T = net.minecraft.server.level.TicketType.create("tfcv_fly", Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));
        final ServerLevel l; final double x0, z0, x1, z1, v, n; final int r; double at; long ticks; final Map<Long, net.minecraft.world.level.ChunkPos> held = new HashMap<>(); int waiting;
        Fly(ServerLevel l, int x0, int z0, int x1, int z1, double v, int r) { this.l = l; this.x0 = x0; this.z0 = z0; this.x1 = x1; this.z1 = z1; this.v = v; this.r = r; n = Math.max(1, Math.hypot(x1 - x0, z1 - z0)); }
        void tick() {
            ticks++; at = Math.min(n, at + v / 20); int x = (int) (x0 + (x1 - x0) * at / n), z = (int) (z0 + (z1 - z0) * at / n), cx = x >> 4, cz = z >> 4;
            var p = War.STAY ? null : org.millenaire.test.TestPlayerManager.get(); if (p != null) { p.teleportTo(l, x + .5, 160, z + .5, 0, 0); org.millenaire.test.TestPlayerManager.confirmTeleport(); }
            var src = l.getChunkSource(); waiting = 0;
            for (var it = held.values().iterator(); it.hasNext(); ) { var c = it.next(); if (Math.hypot(c.x - cx, c.z - cz) > r + 1) { src.removeRegionTicket(T, c, 2, c); it.remove(); } else if (src.getChunkNow(c.x, c.z) == null) waiting++; }
            for (int d = 0; d <= r && waiting < 32; d++) for (int a = -d; a <= d; a++) for (int b = -d; b <= d; b++) if (Math.max(Math.abs(a), Math.abs(b)) == d && Math.hypot(a, b) <= r + .5 && waiting < 32) {
                var c = new net.minecraft.world.level.ChunkPos(cx + a, cz + b); if (held.putIfAbsent(c.toLong(), c) == null) { src.addRegionTicket(T, c, 2, c); waiting++; } }
        }
        public String toString() { return "flown " + Math.round(at) + " of " + Math.round(n) + " blocks in " + ticks / 20 + " s, held " + held.size() + " loading " + waiting + " villages " + VillageSavedData.get(l).getVillageManager().getAllVillages().size(); }
    }


    /** Runs ticks back to back instead of twenty a second. */
    void hurry(net.minecraftforge.event.TickEvent.ServerTickEvent e) {
        if (FLY != null && e.phase == net.minecraftforge.event.TickEvent.Phase.END) FLY.tick();
        if (!FAST || e.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        try {
            if (NEXT == null) { NEXT = net.minecraft.server.MinecraftServer.class.getDeclaredField("f_129726_"); NEXT.setAccessible(true); }
            NEXT.setLong(e.getServer(), net.minecraft.Util.getMillis() - 100);
            // land only grows near a player: treat every watched village as if one were there
            ServerLevel l = e.getServer().overworld(); int speed = l.getGameRules().getInt(net.minecraft.world.level.GameRules.RULE_RANDOMTICKING);
            for (long c : l.getForcedChunks()) {
                var pos = new net.minecraft.world.level.ChunkPos(c); boolean near = false;
                for (var pl : l.players()) near |= pl.distanceToSqr(pos.getMiddleBlockX(), pl.getY(), pos.getMiddleBlockZ()) < 128 * 128;
                var chunk = near ? null : l.getChunkSource().getChunkNow(pos.x, pos.z);
                if (chunk != null) l.tickChunk(chunk, speed);
            }
        } catch (Exception x) { FAST = false; }
    }

    void watch(net.minecraftforge.event.TickEvent.ServerTickEvent e) {
        if (!WATCH || e.phase != net.minecraftforge.event.TickEvent.Phase.END || e.getServer().getTickCount() % 40 != 0) return;
        ServerLevel l = e.getServer().overworld();
        for (Entity x : l.getAllEntities()) if (x instanceof MillVillager m && m.getGoalScheduler() != null && m.getGoalScheduler().getCurrentGoal() != null)
            SEEN.merge(m.getVillagerTypeId().getPath().split("/")[0] + " " + m.getGoalScheduler().getCurrentGoal().id().getPath(), 1, Integer::sum);
    }

    static JsonObject job(String name) throws Exception {
        for (String root : new String[]{"millenaire/gathering_type"}) try (var s = Files.walk(Path.of(root))) {
            Path p = s.filter(x -> x.getFileName().toString().equals(name + ".json")).findFirst().orElse(null);
            if (p != null) return JsonParser.parseReader(new java.io.InputStreamReader(tfcvillages.JsonTranslate.translate(p.toString().replace('\\', '/').replaceFirst("^.*?(?=gathering_type/)", ""), Files.newInputStream(p)), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        }
        return null;
    }

    /** Who makes what each culture's buildings need. */
    static String chain(ServerLevel l) throws Exception {
        StringBuilder out = new StringBuilder();
        for (var cu : new TreeSet<>(ModCultures.getAllCultures().keySet())) {
            Set<String> goals = new TreeSet<>(), made = new TreeSet<>(), logs = new TreeSet<>(), notes = new TreeSet<>();
            for (var v : ModCultures.getAllVillagerTypes().values()) if (v.culture().equals(cu)) v.goals().forEach(g -> goals.add(g.getPath()));
            for (var ps : ModCultures.getAllBuildingPlanSets().values()) if (ps.culture().equals(cu)) for (var vs : ps.variants().values()) for (var lv : vs) {
                var plan = ModCultures.getBuildingPlan(lv.planId());
                if (plan != null && ps.tags().contains("grove")) for (var sp : plan.getPointsByType("treeSpawn")) logs.add(String.valueOf(sp.subtype()) + "=>" + BuiltInRegistries.BLOCK.getKey(org.millenaire.goal.gathering.handler.SaplingPlantingHandler.resolveSaplingFromSubtype(sp.subtype())));
            }
            for (String g : goals) {
                JsonObject j = job(g);
                if (j == null) { notes.add(g); continue; }
                JsonObject p = j.getAsJsonObject("handlerParams"); String h = j.get("handler").getAsString();
                if (p == null) continue;
                for (String k : new String[]{"outputs", "loot", "harvestItems", "bonusItems"}) if (p.has(k)) for (JsonElement e : p.getAsJsonArray(k)) made.add(BuiltInRegistries.ITEM.getKey(tfcvillages.Bridge.item(of(e.getAsJsonObject().get("item").getAsString(), 1).getItem())).toString());
                if (h.equals("smelting")) for (JsonElement e : p.getAsJsonArray("inputs")) {
                    String in = e.getAsJsonObject().get("item").getAsString(), res = "";
                    if (in.startsWith("#")) { out.append(cu.getPath()).append(" FURNACE ").append(g).append(" tag ").append(in).append("\n"); continue; }
                    var box = new net.minecraft.world.SimpleContainer(of(in, 1));
                    for (var rt : List.of(net.minecraft.world.item.crafting.RecipeType.SMELTING, net.minecraft.world.item.crafting.RecipeType.SMOKING, net.minecraft.world.item.crafting.RecipeType.BLASTING))
                        res += " " + rt + "=" + l.getRecipeManager().getRecipeFor((net.minecraft.world.item.crafting.RecipeType) rt, box, l).map(r -> BuiltInRegistries.ITEM.getKey(((net.minecraft.world.item.crafting.Recipe<?>) r).getResultItem(l.registryAccess()).getItem()).toString()).orElse("NONE");
                    out.append(cu.getPath()).append(" FURNACE ").append(g).append(" ").append(in).append(res).append("\n");
                }
            }
            for (String s : logs) { String b = s.substring(s.indexOf("=>") + 2); if (b.contains("wood/sapling/")) made.add(b.replace("sapling", "log")); }
            Map<String, Integer> need = new TreeMap<>();
            Map<String, Set<String>> who = new TreeMap<>();
            for (var ps : ModCultures.getAllBuildingPlanSets().values()) if (ps.culture().equals(cu) && !ps.category().contains("lone") && !ps.category().contains("marvel") && !ps.category().contains("player")) for (var vs : ps.variants().values()) for (var lv : vs)
                lv.requiredResources().forEach((k, n) -> { String i = k.getPath().equals("anywood_log") ? "any log" : BuiltInRegistries.ITEM.getKey(tfcvillages.Bridge.item(BuiltInRegistries.ITEM.get(k))).toString(); need.merge(i, n, Integer::sum); who.computeIfAbsent(i, x -> new TreeSet<>()).add(ps.buildingId()); });
            out.append("== ").append(cu.getPath()).append(" trees ").append(logs).append("\n   code goals ").append(notes).append("\n");
            for (var e : need.entrySet()) if (!made.contains(e.getKey()) && !(e.getKey().equals("any log") && !logs.isEmpty())) out.append("   NOT MADE ").append(e.getKey()).append(" x").append(e.getValue()).append(" for ").append(who.get(e.getKey()).size()).append(" ").append(who.get(e.getKey()).stream().limit(4).toList()).append("\n");
        }
        return out.toString();
    }

    /** Grows each tree the villages plant, spaced as in their groves, and measures it. */
    static String trees(ServerLevel l, int x, int z) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        for (String w : new String[]{"oak", "spruce", "birch", "kapok", "acacia", "blackwood"}) {
            BlockPos base = new BlockPos(x + i++ * 40, 0, z);
            l.getChunk(base);
            BlockPos p = base.atY(200);
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-14, -1, -14), p.offset(14, -1, 14))) l.setBlock(q, BuiltInRegistries.BLOCK.get(new ResourceLocation("tfc:grass/loam")).defaultBlockState(), 2);
            Block sap = BuiltInRegistries.BLOCK.get(new ResourceLocation("tfc:wood/sapling/" + w));
            int grown = 0, logs = 0, top = 0, wide = 0; Map<String, Integer> kinds = new TreeMap<>();
            for (int k = 0; k < 6; k++) {
                for (BlockPos q : BlockPos.betweenClosed(p.offset(-14, 0, -14), p.offset(14, 45, 14))) if (!l.getBlockState(q).isAir()) l.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                l.setBlock(p, sap.defaultBlockState(), 2);
                ((net.minecraft.world.level.block.SaplingBlock) sap).advanceTree(l, p, l.getBlockState(p).setValue(net.minecraft.world.level.block.SaplingBlock.STAGE, 1), l.random);
                if (l.getBlockState(p).getBlock() != sap) grown++;
                for (BlockPos q : BlockPos.betweenClosed(p.offset(-14, 0, -14), p.offset(14, 45, 14))) if (l.getBlockState(q).is(net.minecraft.tags.BlockTags.LOGS)) {
                    logs++; top = Math.max(top, q.getY() - p.getY()); wide = Math.max(wide, Math.max(Math.abs(q.getX() - p.getX()), Math.abs(q.getZ() - p.getZ())));
                    for (ItemStack d : Block.getDrops(l.getBlockState(q), l, q, null)) kinds.merge(BuiltInRegistries.ITEM.getKey(d.getItem()).toString(), d.getCount(), Integer::sum);
                }
            }
            out.append(w).append(" grown ").append(grown).append("/6 logs/tree ").append(logs / 6).append(" tallest log +").append(top).append(" widest ").append(wide).append(" gives ").append(kinds).append("\n");
        }
        return out.toString();
    }

    static String inv(BuildingInventory b, ServerLevel l) {
        Map<String, Integer> m = new TreeMap<>();
        b.scanChests(l).forEach((k, n) -> { String s = BuiltInRegistries.ITEM.getKey(k).toString(); if (s.startsWith("tfc:food/")) m.merge(s.substring(9), n, Integer::sum); });
        return m.toString();
    }

    /** Rye must stay rye through storage, carrying and baking, and still count as grain. */
    static String grain(ServerLevel l) {
        Village v = villages(l).iterator().next();
        BuildingInventory a = v.getTownhall().getInventory();
        BuildingInventory b = v.getBuildings().stream().filter(x -> x.getInventory() != null && x.getInventory() != a).findFirst().get().getInventory();
        Item wheat = of("tfc:food/wheat", 1).getItem(), rye = of("tfc:food/rye", 1).getItem(), bread = of("tfc:food/wheat_bread", 1).getItem();
        for (String g : new String[]{"wheat", "barley", "rye", "oat", "maize", "wheat_bread", "rye_bread", "barley_bread"}) { Item i = of("tfc:food/" + g, 1).getItem(); tfcvillages.Harvests.exact(true); a.remove(l, i, 9999); b.remove(l, i, 9999); tfcvillages.Harvests.exact(false); }
        StringBuilder o = new StringBuilder();
        a.add(l, rye, 6); a.add(l, of("tfc:food/barley", 1).getItem(), 3);
        o.append("stored ").append(inv(a, l)).append(" counts as grain ").append(a.getCount(l, wheat)).append(" (want 9), as rye ").append(a.getCount(l, rye)).append(" (want 6)");
        var carrier = new org.millenaire.entity.VillagerInventory();
        carrier.add(wheat, a.remove(l, wheat, 9));
        o.append("\ncarried ").append(carrier.getAll()).append(" left ").append(inv(a, l));
        b.add(l, wheat, carrier.remove(wheat, 9));
        o.append("\ndelivered ").append(inv(b, l)).append(" (want barley 3 rye 6)");
        tfcvillages.Harvests.craft(true);
        int used = b.remove(l, wheat, 9); b.add(l, bread, 9);
        tfcvillages.Harvests.craft(false);
        o.append("\nbaked from ").append(used).append(": ").append(inv(b, l)).append(" (want barley_bread 3 rye_bread 6), counts as bread ").append(b.getCount(l, bread)).append(" (want 9)");
        b.remove(l, bread, 99);
        return o.toString();
    }

    static float t(ServerLevel l, BlockPos p, int days) {
        return Climate.getTemperature(l, p, Calendars.SERVER, Calendars.SERVER.getCalendarTicks() + days * 24000L);
    }

    /** Puts the materials for the next project in each town hall. */
    static boolean does(net.minecraft.resources.ResourceLocation culture, BuildingPlanSet ps, Set<String> jobs) {
        List<String> all = new ArrayList<>(ps.maleResidents()); all.addAll(ps.femaleResidents());
        for (var vs : ps.variants().values()) for (var lv : vs) { if (lv.level() > 0) continue; if (lv.maleResidents() != null) all.addAll(lv.maleResidents()); if (lv.femaleResidents() != null) all.addAll(lv.femaleResidents()); }
        for (String r : all) for (var v : ModCultures.getAllVillagerTypes().values()) if (v.culture().equals(culture) && v.id().getPath().endsWith("/" + r.substring(r.indexOf(':') + 1).replaceAll(".*/", ""))) for (var g : v.goals()) if (jobs.contains(g.getPath())) return true;
        return false;
    }

    /** For every village type: who can dig and fire stone at the start, and what the first digger's and mason's homes cost in stone. */
    static String first() {
        StringBuilder out = new StringBuilder();
        Set<String> dig = Set.of("mine_stone", "mine_stone_byz"), fire = Set.of("cook_stone", "cook_stone_byz");
        for (var vt : new TreeMap<>(ModCultures.getAllVillageTypes()).values()) {
            if (vt.loneBuilding()) continue;
            boolean d0 = false, f0 = false; String goods = ""; Set<String> homes = new TreeSet<>(); int stoneAtStart = 0;
            for (var s : vt.layout()) {
                var ps = ModCultures.getBuildingPlanSet(s.plan()); if (ps == null) { homes.add("UNKNOWN " + s.plan()); continue; }
                boolean start = s.role().equals("centre") || s.role().equals("start"), d = does(vt.culture(), ps, dig), f = does(vt.culture(), ps, fire);
                if (start) { d0 |= d; f0 |= f; for (var g : ps.startingGoods()) if (g.item().contains("cobble") || g.item().contains("brick")) goods += " " + g.item() + "x" + g.fixedNumber(); continue; }
                if (d || f) for (var vs : ps.variants().values()) for (var lv : vs) if (lv.level() == 0) homes.add(s.role() + " " + ps.buildingId() + (d ? " digs" : "") + (f ? " fires" : "") + " costs " + lv.requiredResources());
            }
            out.append(vt.id().getPath()).append(" START digs=").append(d0).append(" fires=").append(f0).append(goods).append("\n");
            for (String h : homes) out.append("    ").append(h).append("\n");
        }
        return out.toString();
    }

    /** Every block of one building against its blueprint, wrong ones included. */
    static String diff(ServerLevel l, String path) {
        StringBuilder out = new StringBuilder();
        for (Village v : villages(l)) for (BuildingInstance b : v.getBuildings()) {
            if (!b.getPlanId().getPath().contains(path)) continue;
            BuildingPlan plan = ModCultures.getBuildingPlan(b.getPlanId());
            Map<String, Integer> c = new TreeMap<>(); int same = 0, all = 0;
            for (PlacementStep s : org.millenaire.world.BuildingPlacer.compilePlacementSteps(l, plan, BlockPos.ZERO.offset(0, 400, 0), b.getRotation())) {
                BlockState w = s.blockState(), g = l.getBlockState(b.getOrigin().offset(s.relativePos())), want = tfcvillages.Bridge.toWorld(l, b.getOrigin().offset(s.relativePos()), w);
                all++; if (g.getBlock() == want.getBlock()) same++; else c.merge(id(want) + " is " + id(g), 1, Integer::sum);
            }
            var task = b.getConstructionTask();
            out.append(b.getPlanId().getPath()).append(" at ").append(b.getOrigin().toShortString()).append(" operational ").append(b.isOperational()).append(" building ").append(b.isBeingBuilt()).append(" task ").append(task == null ? "none" : "complete=" + task.isComplete()).append(" same ").append(same).append("/").append(all).append(" ").append(top(c, 14)).append("\n");
        }
        return out.toString();
    }

    /** What each village type builds, who lives there and what their jobs are, as the game sees it after translation. */
    static String paths() throws Exception {
        JsonObject all = new JsonObject(), jobs = new JsonObject(), goods = new JsonObject();
        for (var vt : new TreeMap<>(ModCultures.getAllVillageTypes()).values()) {
            JsonObject o = new JsonObject(), need = new JsonObject(); JsonArray goals = new JsonArray(), plans = new JsonArray(); Set<String> gs = new TreeSet<>(), ps2 = new TreeSet<>(); Map<String, String> need2 = new TreeMap<>(); Map<String, Integer> most = new TreeMap<>();
            Deque<ResourceLocation> todo = new ArrayDeque<>();
            for (var s : vt.layout()) todo.add(s.plan());
            while (!todo.isEmpty()) {
                var ps = ModCultures.getBuildingPlanSet(todo.poll());
                if (ps == null || !ps2.add(ps.id().toString())) continue;
                List<String> res = new ArrayList<>(ps.maleResidents()); res.addAll(ps.femaleResidents()); res.addAll(ps.visitors());
                List<String> subs = new ArrayList<>(ps.startingSubBuildings());
                for (var vs : ps.variants().values()) for (var lv : vs) {
                    subs.addAll(lv.subBuildings());
                    if (lv.maleResidents() != null) res.addAll(lv.maleResidents()); if (lv.femaleResidents() != null) res.addAll(lv.femaleResidents());
                    lv.requiredResources().forEach((k, n) -> most.merge(k.toString(), n, Math::max));
                    lv.requiredResources().forEach((k, n) -> need2.merge(k.toString(), ps.buildingId(), (a, b) -> a.contains(b) || a.length() > 90 ? a : a + "," + b));
                }
                for (String s : subs) todo.add(s.contains(":") ? new ResourceLocation(s) : new ResourceLocation("millenaire", ps.id().getPath().replaceAll("/.*", "/") + s));
                for (String r : res) for (var v : ModCultures.getAllVillagerTypes().values()) if (v.culture().equals(vt.culture()) && v.id().getPath().endsWith("/" + r.substring(r.indexOf(':') + 1).replaceAll(".*/", ""))) v.goals().forEach(g -> gs.add(g.getPath()));
            }
            need2.forEach(need::addProperty); gs.forEach(goals::add); ps2.forEach(plans::add);
            o.addProperty("lone", vt.loneBuilding()); o.addProperty("player", vt.playerControlled()); JsonObject mo = new JsonObject(); most.forEach(mo::addProperty); o.add("most", mo); o.add("need", need); o.add("goals", goals); o.add("plans", plans); all.add(vt.id().getPath(), o);
            for (String g : gs) if (!jobs.has(g)) { JsonObject j = job(g); if (j != null) jobs.add(g, j); }
        }
        for (var cu : ModCultures.getAllCultures().keySet()) { JsonObject g = new JsonObject(); var l = TradeGoodsLoader.getGoods(cu); if (l != null) for (var x : l) g.addProperty(x.item(), x.id()); goods.add(cu.getPath(), g); }
        JsonObject costs = new JsonObject();
        for (var ps : ModCultures.getAllBuildingPlanSets().values()) {
            JsonObject b = new JsonObject(); JsonArray vars = new JsonArray(), subs0 = new JsonArray(); ps.startingSubBuildings().forEach(subs0::add);
            for (var vs : ps.variants().values()) { JsonArray ls = new JsonArray(); for (var lv : vs) {
                JsonObject x = new JsonObject(), n = new JsonObject(); lv.requiredResources().forEach((k, v) -> n.addProperty(k.toString(), v)); x.add("cost", n);
                Set<String> res = new TreeSet<>(); if (lv.level() == 0) { res.addAll(ps.maleResidents()); res.addAll(ps.femaleResidents()); } if (lv.maleResidents() != null) res.addAll(lv.maleResidents()); if (lv.femaleResidents() != null) res.addAll(lv.femaleResidents());
                JsonArray ra = new JsonArray(); res.forEach(ra::add); x.add("residents", ra); JsonArray sb = new JsonArray(); lv.subBuildings().forEach(sb::add); x.add("subs", sb); JsonArray rq = new JsonArray(); lv.requiredVillageTags().forEach(rq::add); x.add("wants_tags", rq); JsonArray gv = new JsonArray(); lv.villageTags().forEach(gv::add); x.add("gives_tags", gv); ls.add(x); } vars.add(ls); }
            b.add("variants", vars); b.add("subs", subs0); JsonArray tg = new JsonArray(); ps.tags().forEach(tg::add); b.add("tags", tg); costs.add(ps.id().toString(), b);
        }
        JsonObject r = new JsonObject(); r.add("costs", costs); r.add("types", all); r.add("jobs", jobs); r.add("goods", goods);
        Files.writeString(Path.of("paths.json"), r.toString());
        return "types " + all.size() + " jobs " + jobs.size();
    }

    static String names(Map<Item, Integer> m) { Map<String, Integer> o = new TreeMap<>(); m.forEach((k, n) -> { if (n > 0) o.put(BuiltInRegistries.ITEM.getKey(k).getPath().replace("food/", ""), n); }); return o.toString(); }

    static String deliver(ServerLevel l) throws Exception {
        StringBuilder out = new StringBuilder();
        for (Village v : villages(l)) {
            BuildingInstance th = v.getTownhall();
            if (th == null || th.getInventory() == null || !l.isLoaded(th.getOrigin())) continue;
            BuildingInventory s = th.getInventory();
            for (BlockPos p : s.getChestPositions()) if (l.getBlockEntity(p) instanceof net.minecraft.world.Container c) for (int i = 0; i < c.getContainerSize(); i++) c.setItem(i, ItemStack.EMPTY);
            s.invalidateCache();
            Item wheat = of("tfc:food/wheat", 1).getItem(), carrot = of("tfc:food/carrot", 1).getItem(), rye = of("tfc:food/rye", 1).getItem(), onion = of("tfc:food/onion", 1).getItem(), barley = of("tfc:food/barley", 1).getItem();
            VillagerInventory a = new VillagerInventory(), b = new VillagerInventory();
            tfcvillages.Harvests.exact(true); a.add(rye, 7); a.add(wheat, 2); a.add(onion, 5); b.add(barley, 4); tfcvillages.Harvests.exact(false);
            for (VillagerInventory x : new VillagerInventory[]{a, b}) for (Item i : new Item[]{wheat, carrot}) { int has = x.getCount(i); if (has > 0) { int n = s.add(l, i, has); x.remove(i, n); } }
            out.append(v.getVillageTypeId().getPath()).append(" delivered ").append(names(s.scanChests(l))).append(" (want barley 4, onion 5, rye 7, wheat 2) villagers left ").append(names(a.getAll())).append(names(b.getAll()));
            int n = s.remove(l, wheat, 13); a.add(wheat, n);
            out.append(" picked up ").append(names(a.getAll())).append("\n");
            s.remove(l, carrot, 99); a.clear();
            // food ages: 10 old + 10 new should come out halfway
            ItemStack old = new ItemStack(rye, 10); long now = Calendars.SERVER.getTicks(); FoodCapability.get(old).setCreationDate(now - 24000L * 4);
            if (l.getBlockEntity(s.getChestPositions().get(0)) instanceof net.minecraft.world.Container c) { c.setItem(0, old); s.invalidateCache(); tfcvillages.Harvests.exact(true); s.add(l, rye, 10); tfcvillages.Harvests.exact(false); ItemStack got = c.getItem(0); out.append(" pile of ").append(got.getCount()).append(" is ").append(String.format("%.1f", (now - FoodCapability.get(got).getCreationDate()) / 24000f)).append(" days old (want 2.0)\n"); c.setItem(0, ItemStack.EMPTY); }
            // herd rules
            var type = EntityType.byString("tfc:cow").get(); List<net.minecraft.world.entity.Mob> herd = new ArrayList<>();
            String[] kinds = {"M", "M", "F", "F", "oldF"};
            for (String k : kinds) { var e = (net.minecraft.world.entity.animal.Animal) type.create(l); var t2 = (net.dries007.tfc.common.entities.livestock.TFCAnimalProperties) e; t2.setGender(k.endsWith("M") ? net.dries007.tfc.common.entities.livestock.TFCAnimalProperties.Gender.MALE : net.dries007.tfc.common.entities.livestock.TFCAnimalProperties.Gender.FEMALE); t2.setBirthDay(t2.getCalendar().getTotalDays() - 200); if (k.startsWith("old")) t2.setOldDay(t2.getCalendar().getTotalDays() - 1); herd.add(e); }
            java.util.function.Function<Collection<?>, String> show = m -> { StringBuilder z = new StringBuilder(); for (Object o : m) { var t2 = (net.dries007.tfc.common.entities.livestock.TFCAnimalProperties) o; z.append(t2.getAgeType() == net.dries007.tfc.common.entities.livestock.TFCAnimalProperties.Age.OLD ? "old" : "").append(t2.getGender().name().charAt(0)).append(" "); } return z.toString(); };
            out.append(" cull MMFF+oldF: ").append(show.apply(tfcvillages.Livestock.surplus(herd)));
            herd.remove(4); out.append("| MMFF: ").append(show.apply(tfcvillages.Livestock.surplus(herd)));
            herd.remove(0); out.append("| MFF: ").append(show.apply(tfcvillages.Livestock.surplus(herd))); 
            List<net.minecraft.world.entity.animal.Animal> pen = new ArrayList<>(); for (var h : herd) pen.add((net.minecraft.world.entity.animal.Animal) h);
            out.append("| MFF counts ").append(tfcvillages.Livestock.standing(pen).size()); pen.remove(0); out.append(" FF counts ").append(tfcvillages.Livestock.standing(pen).size()).append(" (want oldF; M; F; 3; 1)\n");
            break;
        }
        return out.toString();
    }

    /** How far each loaded village has built itself, and what its next project still lacks. */
    static String grown(ServerLevel l) {
        StringBuilder out = new StringBuilder();
        for (Village v : villages(l)) {
            if (v.getTownhall() == null || !l.isLoaded(v.getTownhall().getOrigin())) continue;
            int stages = 0, up = 0; List<String> now = new ArrayList<>();
            for (BuildingInstance b : v.getBuildings()) {
                if (b.isOperational()) { up++; stages += b.getLevel() + (b.isBeingBuilt() ? 0 : 1); }
                var t = b.getConstructionTask(); if (t != null && !t.isComplete()) now.add(b.getPlanId().getPath().replaceAll(".*/", "") + " " + t.getNextStepIndex());
            }
            int people = 0; Map<String, Integer> jobs = new TreeMap<>(); for (var r : v.getVillagerRecords().values()) people++;
            out.append("\n").append(v.getVillageTypeId().getPath()).append(" stages ").append(stages).append(" of ").append(VillageGrowthManager.countTotalProjects(ModCultures.getVillageType(v.getVillageTypeId()))).append(" projects, buildings ").append(up).append("/").append(v.getBuildings().size()).append(", people ").append(people).append(", building ").append(now);
            var p = v.getPendingProject();
            if (p != null) { out.append(", next ").append(p.planSetId().getPath()).append(" ").append(p.level()).append(" lacks ["); var need = ModCultures.getBuildingPlanSet(p.planSetId()).getLevel(p.variant(), p.level()).requiredResources();
                need.forEach((k, n) -> { if (k.getPath().contains("anywood")) return; int has = v.getTownhall().getInventory().getCount(l, BuiltInRegistries.ITEM.get(k)); if (has < n) out.append(k.getPath()).append(" ").append(has).append("/").append(n).append(" "); }); out.append("]"); }
        }
        return out.toString();
    }

    static int COCOA;

    static String supply(ServerLevel l) {
        StringBuilder out = new StringBuilder();
        for (Village v : villages(l)) {
            var p = v.getPendingProject();
            if (p == null || v.getTownhall() == null) continue;
            BuildingPlanSet ps = ModCultures.getBuildingPlanSet(p.planSetId());
            var need = ps.getLevel(p.variant(), p.level()).requiredResources();
            out.append(v.getVillageName()).append(" ").append(p.planSetId()).append(" needs ").append(need).append(" ");
            need.forEach((k, n) -> {
                Item it = k.toString().equals("millenaire:anywood_log") ? of("tfc:wood/log/ash", 1).getItem() : BuiltInRegistries.ITEM.get(k);
                Item give = k.toString().equals("tfc:rock/cobble/limestone") ? of("tfc:rock/cobble/basalt", 1).getItem() : it;
                int lack = n - v.getTownhall().getInventory().getCount(l, it);
                if (lack > 0) v.getTownhall().getInventory().add(l, give, lack);
            });
        }
        return out.toString();
    }

    static String herd(ServerLevel l) {
        Map<String, Integer> n = new TreeMap<>();
        for (Entity e : l.getAllEntities()) {
            if (e instanceof net.dries007.tfc.common.entities.livestock.TFCAnimalProperties a) {
                String k = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()) + (e.getTags().contains("millenaire_pen") ? " pen" : " other") + " " + a.getGender() + " " + a.getAgeType() + (a.isFertilized() ? " PREGNANT" : "") + (a.isHungry() ? " hungry" : " fed") + String.format(" fam%.1f", a.getFamiliarity());
                n.merge(k, 1, Integer::sum);
            } else if (e instanceof net.minecraft.world.entity.animal.Animal) n.merge("vanilla " + BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()), 1, Integer::sum);
        }
        return "day " + Calendars.SERVER.getTotalDays() + " " + String.join("\n ", n.entrySet().stream().map(Object::toString).toList());
    }

    static String snap(ServerLevel l) {
        SNAP.clear();
        for (Village v : villages(l)) each(l, v, (p, s, b) -> { if (!s.isAir() && b.isOperational() && !b.isBeingBuilt()) SNAP.put(p, s); });
        return "remembered " + SNAP.size();
    }

    static String changed(ServerLevel l) {
        Map<String, Integer> c = new TreeMap<>();
        int n = 0;
        for (var e : SNAP.entrySet()) {
            BlockState now = l.getBlockState(e.getKey());
            if (now.getBlock() != e.getValue().getBlock()) { n++; c.merge(id(e.getValue()) + " -> " + id(now), 1, Integer::sum); }
        }
        return "changed " + n + " of " + SNAP.size() + " " + top(c, 40);
    }
}
