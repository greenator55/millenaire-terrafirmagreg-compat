package tfcvillages;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.dries007.tfc.common.blockentities.TickCounterBlockEntity;
import net.dries007.tfc.common.blocks.wood.TFCSaplingBlock;
import net.dries007.tfc.common.capabilities.food.FoodCapability;
import net.dries007.tfc.common.capabilities.food.IFood;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LevelWriter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Translates between Millenaire's vanilla vocabulary and TFC's world. The bytecode pass and the mixins call these. */
public final class Bridge {
    private static final Map<Block, Block> GROUND = new ConcurrentHashMap<>();
    private static final Map<Item, Item> CANON = new ConcurrentHashMap<>();
    private static final Map<BlockState, BlockState> STATES = new ConcurrentHashMap<>();
    /** Creation date to give food that is changing hands in a trade, so a sale never makes it fresh again. */
    private static final ThreadLocal<Long> FOOD_DATE = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> TRADING = ThreadLocal.withInitial(() -> false);

    private Bridge() {
    }

    // ---- reading the world -------------------------------------------------------------------

    /** The vanilla ground block Millenaire should see for this block, or the block itself. */
    public static Block ground(Block block) {
        return GROUND.computeIfAbsent(block, Bridge::computeGround);
    }

    public static Block find(String id) {
        return BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(id)).orElse(null);
    }

    private static Block computeGround(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        String ns = id.getNamespace(), p = id.getPath();
        if (!ns.equals("tfc") && !ns.equals("tfg")) return block;
        if (p.contains("mars") || p.contains("mycelium")) return block;
        if (p.startsWith("grass/") || p.startsWith("clay_grass/") || p.startsWith("kaolin_clay_grass")) return Blocks.GRASS_BLOCK;
        if (p.startsWith("dirt/") || p.startsWith("rooted_dirt/") || p.startsWith("coarse_dirt/") || p.startsWith("duff/") || p.startsWith("muddy_roots/")) return Blocks.DIRT;
        if (p.startsWith("mud/")) return Blocks.MUD;
        if (p.startsWith("farmland/")) return Blocks.FARMLAND;
        if (p.startsWith("grass_path/")) return Blocks.DIRT_PATH;
        if (p.startsWith("clay/")) return Blocks.CLAY;
        if (p.startsWith("sand/") && p.indexOf('/', 5) < 0) return p.equals("sand/red") ? Blocks.RED_SAND : Blocks.SAND;
        if (p.startsWith("raw_sandstone/") && !p.contains("_s") && !p.contains("_wall")) return Blocks.SANDSTONE;
        if (p.startsWith("rock/gravel")) return Blocks.GRAVEL;
        if ((p.startsWith("rock/raw/") || p.startsWith("rock/hardened")) && !p.endsWith("_slab") && !p.endsWith("_stairs") && !p.endsWith("_wall")) return Blocks.STONE;
        if (p.equals("snow_pile")) return Blocks.SNOW;
        return block;
    }

    /** Stands in for {@code state.is(block)}. */
    public static boolean is(BlockState state, Block block) {
        Block own = state.getBlock();
        // Planning signs are placed as TFC signs and must be recognised when it is time to take them down.
        return own == block || ground(own) == block || block == Blocks.OAK_SIGN && own == block(block) || block == Blocks.JUNGLE_LOG && own == block(block);
    }

    /** Stands in for {@code state.is(tag)}. TFC keeps its grass out of the vanilla dirt tag, which Millenaire expects to hold all soil. */
    public static boolean isIn(BlockState state, TagKey<Block> tag) {
        return state.is(tag) || tag == BlockTags.DIRT && isSoil(state);
    }

    public static boolean isSoil(BlockState state) {
        Block g = ground(state.getBlock());
        return g == Blocks.GRASS_BLOCK || g == Blocks.DIRT;
    }

    /** Stands in for {@code state.getBlock()} where terrain is being judged. */
    public static Block blockOf(BlockState state) {
        return ground(state.getBlock());
    }

    // ---- changing the world ------------------------------------------------------------------

    /** Stands in for {@code level.setBlock(...)}. */
    public static boolean setBlock(LevelWriter level, BlockPos pos, BlockState state, int flags) {
        BlockState out = level instanceof LevelReader reader ? toWorld(reader, pos, state) : state;
        boolean done = level.setBlock(pos, out, flags);
        if (done && out.getBlock() instanceof TFCSaplingBlock && level instanceof Level world) TickCounterBlockEntity.reset(world, pos);
        return done;
    }

    public static BlockState toWorld(LevelReader level, BlockPos pos, BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!id.getNamespace().equals("minecraft") || state.isAir()) return state;
        Block b = state.getBlock();
        String kind = b == Blocks.DIRT ? "dirt/" : b == Blocks.GRASS_BLOCK ? "grass/" : b == Blocks.FARMLAND ? "farmland/"
            : b == Blocks.DIRT_PATH ? "grass_path/" : b == Blocks.COARSE_DIRT ? "coarse_dirt/" : b == Blocks.PODZOL ? "grass/"
            : b == Blocks.MYCELIUM ? "grass/" : b == Blocks.MUD ? "mud/" : null;
        if (kind != null) return soil(level, pos, kind);
        if (b == Blocks.SAND || b == Blocks.RED_SAND || b == Blocks.GRAVEL || b == Blocks.CLAY) {
            BlockState local = localLike(level, pos, b);
            if (local != null) return local;
            return byId(b == Blocks.GRAVEL ? "tfc:rock/gravel/limestone" : b == Blocks.CLAY ? "tfc:clay/loam" : b == Blocks.RED_SAND ? "tfc:sand/red" : "tfc:sand/yellow", state);
        }
        return STATES.computeIfAbsent(state, Bridge::translateState);
    }

    public static Block block(Block block) {
        if (block == null) return null;
        String id = BuiltInRegistries.BLOCK.getKey(block).toString(), to = IdMap.block(id);
        return to.equals(id) ? block : BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(to)).orElse(block);
    }

    private static BlockState translateState(BlockState state) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        String to = IdMap.block(id);
        // TFC's stand-ins for tall plants are one block high, so the upper half is left out.
        if (state.getBlock() instanceof net.minecraft.world.level.block.DoublePlantBlock && !to.equals(id)
            && state.getValue(net.minecraft.world.level.block.DoublePlantBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER) return Blocks.AIR.defaultBlockState();
        return to.equals(id) ? state : byId(to, state);
    }

    private static BlockState byId(String id, BlockState like) {
        Block block = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(id)).orElse(null);
        if (block == null) return like;
        BlockState out = block.defaultBlockState();
        for (Property<?> p : like.getProperties()) out = copy(like, out, p);
        return out;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static BlockState copy(BlockState from, BlockState to, Property p) {
        Property<?> same = to.getBlock().getStateDefinition().getProperty(p.getName());
        if (same == null) return to;
        java.util.Optional value = same.getValue(p.getName(from.getValue(p)));
        return value.isPresent() ? (BlockState) to.setValue((Property) same, (Comparable) value.get()) : to;
    }

    private static final String[] SOILS = {"silt", "loam", "sandy_loam", "silty_loam", "alfisol", "mollisol", "oxisol", "podzol"};

    /** The same kind of soil as the ground around it. */
    private static BlockState soil(LevelReader level, BlockPos pos, String kind) {
        String variant = nearSoil(level, pos);
        if (variant == null) variant = "loam";
        boolean tfg = variant.equals("alfisol") || variant.equals("mollisol") || variant.equals("oxisol") || variant.equals("podzol");
        return byId((tfg || kind.equals("coarse_dirt/") ? "tfg:" : "tfc:") + kind + variant, Blocks.DIRT.defaultBlockState());
    }

    private static String nearSoil(LevelReader level, BlockPos pos) {
        for (int r = 0; r <= 4; r++) for (int dy = 0; dy >= -4; dy--) for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos at = pos.relative(d, r).above(dy);
            String v = level.hasChunkAt(at) ? soilVariant(level.getBlockState(at).getBlock()) : null;
            if (v != null) return v;
        }
        // Nothing beside it: use the natural surface further out.
        for (int r = 6; r <= 30; r += 3) for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos at = pos.relative(d, r);
            if (!level.hasChunkAt(at)) continue;
            BlockPos top = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
            for (int dy = 0; dy >= -4; dy--) {
                String v = soilVariant(level.getBlockState(top.above(dy)).getBlock());
                if (v != null) return v;
            }
        }
        return null;
    }

    private static String soilVariant(Block block) {
        Block g = ground(block);
        if (g == block || g != Blocks.DIRT && g != Blocks.GRASS_BLOCK && g != Blocks.FARMLAND && g != Blocks.DIRT_PATH && g != Blocks.MUD && g != Blocks.CLAY) return null;
        String p = BuiltInRegistries.BLOCK.getKey(block).getPath();
        String v = p.substring(p.lastIndexOf('/') + 1);
        for (String s : SOILS) if (s.equals(v)) return v;
        return null;
    }

    private static BlockState localLike(LevelReader level, BlockPos pos, Block vanilla) {
        for (int r = 0; r <= 4; r++) for (int dy = 0; dy >= -4; dy--) for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos at = pos.relative(d, r).above(dy);
            if (!level.hasChunkAt(at)) continue;
            BlockState s = level.getBlockState(at);
            if (s.getBlock() != vanilla && ground(s.getBlock()) == vanilla) return s.getBlock().defaultBlockState();
        }
        return null;
    }

    // ---- items -------------------------------------------------------------------------------

    /** The one item a village uses for a whole family (any rock's cobble, any sand...), and never a vanilla item TFC removes. */
    public static Item item(Item item) {
        return item == null ? null : CANON.computeIfAbsent(item, Bridge::computeCanon);
    }

    private static final Map<String, String> WOODS = new HashMap<>();

    static {
        for (String s : new String[]{"ash", "chestnut", "maple", "sycamore", "willow", "eucalyptus", "beech", "mahoe"}) WOODS.put(s, "oak");
        for (String s : new String[]{"pine", "douglas_fir", "sequoia", "white_cedar", "cypress", "araucaria"}) WOODS.put(s, "spruce");
        for (String s : new String[]{"aspen", "poplar"}) WOODS.put(s, "birch");
        for (String s : new String[]{"palm", "mangrove", "mahogany", "teak", "tualang", "fig", "hevea"}) WOODS.put(s, "kapok");
        for (String s : new String[]{"hickory", "rosewood", "ironwood", "ipe"}) WOODS.put(s, "blackwood");
        for (String s : new String[]{"baobab", "gum_arabic"}) WOODS.put(s, "acacia");
    }

    private static Item computeCanon(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        String ns = id.getNamespace(), p = id.getPath(), to = null;
        if (ns.equals("minecraft")) to = IdMap.ITEMS.get(id.toString());
        else if (ns.equals("tfc") || ns.equals("tfg") || ns.equals("afc")) {
            boolean shaped = p.endsWith("_slab") || p.endsWith("_stairs") || p.endsWith("_wall");
            if (!shaped && p.startsWith("rock/cobble/")) to = "tfc:rock/cobble/limestone";
            else if (!shaped && p.startsWith("rock/mossy_cobble/")) to = "tfc:rock/mossy_cobble/limestone";
            else if (!shaped && p.startsWith("rock/gravel")) to = "tfc:rock/gravel/limestone";
            else if (ns.equals("tfc") && p.startsWith("brick/")) to = "tfc:brick/limestone";
            else if (!shaped && p.startsWith("rock/bricks/")) to = "tfc:rock/bricks/limestone";
            else if (!shaped && p.startsWith("rock/raw/")) to = "tfc:rock/raw/diorite";
            else if (!shaped && p.startsWith("rock/smooth/")) to = "tfc:rock/smooth/diorite";
            else if (ns.equals("tfc") && p.startsWith("sand/")) to = "tfc:sand/yellow";
            else if (!shaped && p.startsWith("raw_sandstone/")) to = "tfc:raw_sandstone/yellow";
            else if (p.equals("seeds/barley") || p.equals("seeds/rye") || p.equals("seeds/oat") || p.equals("seeds/maize")) to = "tfc:seeds/wheat";
            else if (p.startsWith("dirt/")) to = "tfc:dirt/loam";
            else if (p.startsWith("coarse_dirt/")) to = "tfg:coarse_dirt/loam";
            else if (p.startsWith("wood/log/")) {
                String w = WOODS.get(p.substring(9));
                if (w != null) to = "tfc:wood/log/" + w;
            }
        }
        if (to == null) return item;
        Item out = BuiltInRegistries.ITEM.getOptional(new ResourceLocation(to)).orElse(Items.AIR);
        return out == Items.AIR ? item : out;
    }

    public static boolean isRotten(ItemStack stack) {
        return !stack.isEmpty() && FoodCapability.isRotten(stack);
    }

    /** Stands in for {@code stack.is(item)} inside village storage. */
    public static boolean stackIs(ItemStack stack, Item item) {
        return !stack.isEmpty() && item(stack.getItem()) == item(item) && !isRotten(stack);
    }

    /** Stands in for {@code new ItemStack(item, count)} inside village storage and trades. */
    public static ItemStack dated(ItemStack stack) {
        Long date = FOOD_DATE.get();
        IFood food = date == null ? null : FoodCapability.get(stack);
        if (food != null && (food.getCreationDate() < 0 || food.getCreationDate() > date)) food.setCreationDate(date);
        return stack;
    }

    /** Adds to a stack, at the average age of what was there and what is added. */
    public static void pile(ItemStack stack, int count) {
        IFood food = FoodCapability.get(stack);
        long there = food == null ? -1 : food.getCreationDate();
        if (there >= 0) {
            Long date = FOOD_DATE.get();
            long added = date != null ? date : net.dries007.tfc.util.calendar.Calendars.SERVER.getTicks();
            food.setCreationDate((there * stack.getCount() + added * count) / (stack.getCount() + count));
        }
        stack.grow(count);
    }

    /** Stands in for {@code block.asItem()}: what a builder holds is what he places. */
    public static Item itemOf(Block block) {
        return block(block).asItem();
    }

    public static void beginTrade() {
        FOOD_DATE.remove();
        TRADING.set(true);
    }

    public static void endTrade() {
        FOOD_DATE.remove();
        TRADING.set(false);
    }

    /** Remembers the oldest creation date among food being handed over. */
    public static void noteFood(ItemStack stack) {
        if (!TRADING.get()) return;
        IFood food = FoodCapability.get(stack);
        if (food == null || food.getCreationDate() < 0) return;
        Long now = FOOD_DATE.get();
        if (now == null || food.getCreationDate() < now) FOOD_DATE.set(food.getCreationDate());
    }

    public static Map<ResourceLocation, Integer> cost(Map<ResourceLocation, Integer> vanilla) {
        Map<ResourceLocation, Integer> out = new LinkedHashMap<>();
        vanilla.forEach((k, v) -> {
            if (!IdMap.DROP.contains(k.toString())) out.merge(new ResourceLocation(IdMap.PAY.getOrDefault(k.toString(), IdMap.item(k.toString()))), v, Integer::sum);
        });
        return out;
    }

    static boolean hasAny(Collection<ItemStack> stacks) {
        for (ItemStack s : stacks) if (!s.isEmpty()) return true;
        return false;
    }
}
