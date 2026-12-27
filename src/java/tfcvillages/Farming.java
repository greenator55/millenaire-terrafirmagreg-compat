package tfcvillages;

import java.util.ArrayList;
import java.util.List;
import net.dries007.tfc.common.blockentities.FarmlandBlockEntity;
import net.dries007.tfc.common.blocks.crop.CropBlock;
import net.dries007.tfc.common.blocks.crop.ICropBlock;
import net.dries007.tfc.common.blocks.soil.FarmlandBlock;
import net.dries007.tfc.util.calendar.Calendars;
import net.dries007.tfc.util.calendar.ICalendar;
import net.dries007.tfc.util.climate.Climate;
import net.dries007.tfc.util.climate.ClimateRange;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.millenaire.entity.VillagerInventory;

public final class Farming {
    /** Crops ripen in 12 to 24 days, so farmers look this far ahead before sowing. */
    private static final int[] DAYS_AHEAD = {0, 4, 8, 12, 16, 20, 24};

    private Farming() {
    }

    /** Leaves out soil where nothing the farmer could sow would survive to harvest. */
    public static List<BlockPos> sowable(ServerLevel level, Block crop, List<BlockPos> soils) {
        if (!(crop instanceof ICropBlock)) return soils;
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos soil : soils) {
            if (!level.isLoaded(soil)) continue;
            Block above = level.getBlockState(soil.above()).getBlock();
            boolean growing = above instanceof ICropBlock && !(above instanceof net.dries007.tfc.common.blocks.crop.DeadCropBlock);
            if (!growing && choose(level, crop, soil) != null) out.add(soil);
        }
        return out;
    }

    /** The first crop of the family that this spot's climate will carry to harvest, or null. */
    public static Block choose(ServerLevel level, Block crop, BlockPos soil) {
        long now = level.getGameTime(), day = Calendars.get(level).getTotalDays();
        Spot spot = new Spot(crop, soil.asLong());
        Choice known = CHOSEN.get(spot);
        if (known != null && known.day == day && now >= known.at && now - known.at < 600) return known.crop;
        if (CHOSEN.size() > 20000) CHOSEN.clear();
        Block chosen = judge(level, crop, soil);
        CHOSEN.put(spot, new Choice(chosen, day, now));
        return chosen;
    }

    private record Spot(Block crop, long soil) {
    }

    private record Choice(Block crop, long day, long at) {
    }

    /** Water and climate are slow to judge and slow to change. */
    private static final java.util.Map<Spot, Choice> CHOSEN = new java.util.concurrent.ConcurrentHashMap<>();

    private static Block judge(ServerLevel level, Block crop, BlockPos soil) {
        List<String> options = Harvests.CROPS.get(BuiltInRegistries.BLOCK.getKey(crop).toString());
        if (options == null) return crop instanceof ICropBlock c && !survives(level, c.getClimateRange(), soil) ? null : crop;
        for (String id : options) if (Bridge.find(id) instanceof ICropBlock c && survives(level, c.getClimateRange(), soil)) return (Block) c;
        return null;
    }

    /** Whether a harvest job set up for one crop should also take this one. */
    public static boolean ripeRelative(Block wanted, BlockState state) {
        List<String> options = Harvests.CROPS.get(BuiltInRegistries.BLOCK.getKey(wanted).toString());
        return options != null && state.getBlock() instanceof CropBlock crop && options.contains(BuiltInRegistries.BLOCK.getKey(crop).toString())
            && state.getValue(crop.getAgeProperty()) == crop.getMaxAge();
    }

    static boolean survives(ServerLevel level, ClimateRange range, BlockPos soil) {
        int water = FarmlandBlock.getHydration(level, soil);
        if (range.checkHydration(water, false) != ClimateRange.Result.VALID) return false;
        ICalendar calendar = Calendars.get(level);
        long now = calendar.getCalendarTicks();
        for (int days : DAYS_AHEAD) {
            float t = Climate.getTemperature(level, soil, calendar, now + days * 24000L);
            // It must be able to grow today, and must not be killed by frost or heat later.
            if (range.checkTemperature(t, days > 0) != ClimateRange.Result.VALID) return false;
        }
        return true;
    }

    /** How full of the crop's main nutrient a village keeps its fields. A player with fertiliser can do twice as well. */
    private static final float COMPOST = 0.5F;

    /** Farmers dig in compost as they sow. */
    public static void compost(ServerLevel level, BlockPos soil) {
        if (level.getBlockState(soil.above()).getBlock() instanceof ICropBlock crop && level.getBlockEntity(soil) instanceof FarmlandBlockEntity farmland
            && farmland.getNutrient(crop.getPrimaryNutrient()) < COMPOST) farmland.setNutrient(crop.getPrimaryNutrient(), COMPOST);
    }

    /** Breaks a crop and returns what TFC says it yields, which depends on how well it grew. */
    public static List<ItemStack> harvest(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        BlockEntity entity = level.getBlockEntity(pos);
        List<ItemStack> drops = Block.getDrops(state, level, pos, entity);
        level.destroyBlock(pos, false);
        return drops;
    }

    public static void collect(VillagerInventory inventory, List<ItemStack> drops) {
        Harvests.forget();
        Harvests.exact(true);
        try {
            for (ItemStack drop : drops) {
                if (drop.isEmpty()) continue;
                // Millenaire's vegetable plots need no seed, so only grain seed is worth keeping.
                String id = BuiltInRegistries.ITEM.getKey(Bridge.item(drop.getItem())).toString();
                if (!id.startsWith("tfc:seeds/") || id.equals("tfc:seeds/wheat")) inventory.add(drop.getItem(), drop.getCount());
            }
        } finally {
            Harvests.exact(false);
        }
    }

    /** The TFC sapling for a TFC leaf block, or null for other leaves. */
    public static Item saplingFor(BlockState leaves) {
        String id = BuiltInRegistries.BLOCK.getKey(leaves.getBlock()).toString();
        int i = id.indexOf("wood/leaves/");
        if (i < 0) return null;
        return BuiltInRegistries.ITEM.getOptional(new net.minecraft.resources.ResourceLocation(id.replace("wood/leaves/", "wood/sapling/"))).orElse(null);
    }
}
