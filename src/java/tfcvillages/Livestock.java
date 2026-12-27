package tfcvillages;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import net.dries007.tfc.common.entities.livestock.OviparousAnimal;
import net.dries007.tfc.common.entities.livestock.TFCAnimalProperties;
import net.dries007.tfc.common.entities.livestock.TFCAnimalProperties.Age;
import net.dries007.tfc.common.entities.livestock.TFCAnimalProperties.Gender;
import net.dries007.tfc.common.entities.livestock.WoolyAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import org.millenaire.entity.VillagerInventory;

/** Villagers keep TFC livestock the way a player must: fed daily, tamed over time, males with females, and nothing before it is due. */
public final class Livestock {
    private static final int PEN_RADIUS = 15;
    /** What TFC gives a player for one feeding. */
    private static final float FAMILIARITY_PER_FEED = 0.06F;
    /** Village herds start tame enough to breed, since villagers raised them. */
    private static final float HERD_FAMILIARITY = 0.35F;

    private Livestock() {
    }

    public static EntityType<?> type(EntityType<?> vanilla) {
        if (vanilla == null) return null;
        String to = IdMap.ENTITIES.get(BuiltInRegistries.ENTITY_TYPE.getKey(vanilla).toString());
        return to == null ? vanilla : BuiltInRegistries.ENTITY_TYPE.getOptional(new ResourceLocation(to)).orElse(null);
    }

    /** Stands in for {@code level.addFreshEntity(animal)}: one male, the rest females, all grown and used to people. */
    public static boolean joinHerd(ServerLevel level, Entity entity) {
        if (entity instanceof TFCAnimalProperties animal && entity instanceof Animal mob) {
            animal.initCommonAnimalData(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.STRUCTURE);
            boolean hasMale = !level.getEntitiesOfClass(Animal.class, mob.getBoundingBox().inflate(PEN_RADIUS),
                a -> a != mob && a.getType() == mob.getType() && a instanceof TFCAnimalProperties o && o.getGender() == Gender.MALE && o.getAgeType() != Age.OLD).isEmpty();
            // a newcomer takes the place of an animal past its years
            level.getEntitiesOfClass(Animal.class, mob.getBoundingBox().inflate(PEN_RADIUS), a -> a != mob && a.getType() == mob.getType() && isOld(a)).stream().findFirst().ifPresent(Entity::discard);
            animal.setGender(hasMale ? Gender.FEMALE : Gender.MALE);
            animal.setBirthDay(animal.getCalendar().getTotalDays() - animal.getDaysToAdulthood() - 1 - level.random.nextInt(8));
            animal.setFamiliarity(HERD_FAMILIARITY);
            if (mob instanceof net.dries007.tfc.common.entities.livestock.MammalProperties mammal) mammal.setPregnantTime(-1L);
            mob.setPersistenceRequired();
            mob.getPersistentData().putLong(PEN, mob.blockPosition().asLong());
        }
        return level.addFreshEntity(entity);
    }

    /** Where an animal belongs. Only the village's own animals have it, never a player's. */
    private static final String PEN = "tfcvillages:pen";
    private static final int STRAY = 64;

    /** Some pens have no fence. At night the village's own strays come home, so that it does not keep replacing them. */
    public static <T extends Animal> void gather(ServerLevel level, Class<T> kind, AABB pen, java.util.function.Predicate<? super T> which) {
        for (T a : level.getEntitiesOfClass(kind, pen.inflate(STRAY, 32, STRAY), x -> which.test(x) && x.isAlive() && !x.isLeashed() && !x.isPassenger() && x.getPersistentData().contains(PEN))) {
            BlockPos home = BlockPos.of(a.getPersistentData().getLong(PEN));
            if (pen.contains(home.getX() + 0.5, home.getY() + 0.5, home.getZ() + 0.5) && !pen.contains(a.position())) a.teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
        }
    }

    private static boolean isOld(Entity animal) {
        return animal instanceof TFCAnimalProperties tfc && tfc.getAgeType() == Age.OLD;
    }

    /** The herd as the village counts it: old animals no longer matter, and a herd without a male or without a female is one short. */
    public static <T extends Animal> List<T> standing(List<T> all) {
        if (all.isEmpty() || !(all.get(0) instanceof TFCAnimalProperties)) return all;
        List<T> out = new ArrayList<>(all);
        out.removeIf(Livestock::isOld);
        boolean male = false, female = false;
        for (T a : out) {
            if (((TFCAnimalProperties) a).getGender() == Gender.MALE) male = true;
            else female = true;
        }
        if (out.size() > 1 && !(male && female)) out.remove(out.size() - 1);
        return out;
    }

    /** Which of a pen's grown animals may be slaughtered: old ones first, then males beyond the first, then females beyond the first. */
    public static Collection<? extends Mob> surplus(Collection<? extends Mob> adults) {
        List<Mob> old = new ArrayList<>(), males = new ArrayList<>(), females = new ArrayList<>();
        for (Mob a : adults) {
            if (!(a instanceof TFCAnimalProperties tfc)) return adults;
            (isOld(a) ? old : tfc.getGender() == Gender.MALE ? males : females).add(a);
        }
        if (!old.isEmpty()) return old;
        List<Mob> from = males.size() > 1 ? males : females;
        // the one with the most years left stays
        from.sort(Comparator.comparingInt(a -> -((TFCAnimalProperties) a).getUses()));
        return from.isEmpty() ? from : from.subList(0, from.size() - 1);
    }

    /** Adults waiting for today's feed. */
    public static boolean wantsFeeding(Animal animal) {
        return animal instanceof TFCAnimalProperties tfc ? animal.isAlive() && tfc.getAgeType() == Age.ADULT && tfc.isHungry() : false;
    }

    /** A sheaf of wheat is grain on the stalk, so animals that eat grain accept it. */
    public static boolean eats(Animal animal, ItemStack stack) {
        if (animal.isFood(stack)) return true;
        if (!(animal instanceof TFCAnimalProperties)) return false;
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        return Harvests.FAMILIES.get("tfc:food/wheat").contains(id) && !Bridge.isRotten(stack);
    }

    /** Stands in for {@code animal.setInLove(null)}. */
    public static void feed(Animal animal) {
        Harvests.forget();
        if (!(animal instanceof TFCAnimalProperties fed)) {
            animal.setInLove(null);
            return;
        }
        long today = fed.getCalendar().getTotalDays();
        fed.setLastFed(today);
        fed.setLastFamiliarityDecay(today);
        if (fed.getFamiliarity() < fed.getAdultFamiliarityCap()) fed.setFamiliarity(Math.min(fed.getFamiliarity() + FAMILIARITY_PER_FEED, fed.getAdultFamiliarityCap()));
        if (!(animal.level() instanceof ServerLevel level) || !fed.isReadyToMate()) return;
        for (Animal other : level.getEntitiesOfClass(Animal.class, animal.getBoundingBox().inflate(PEN_RADIUS), a -> a != animal && a.isAlive() && a.getType() == animal.getType())) {
            TFCAnimalProperties mate = (TFCAnimalProperties) other;
            if (mate.getGender() == fed.getGender() || !mate.isReadyToMate()) continue;
            boolean fedIsFemale = fed.getGender() == Gender.FEMALE;
            mate(level, fedIsFemale ? animal : other, fedIsFemale ? other : animal);
            return;
        }
    }

    private static void mate(ServerLevel level, Animal female, Animal male) {
        TFCAnimalProperties mother = (TFCAnimalProperties) female, father = (TFCAnimalProperties) male;
        long now = mother.getCalendar().getTicks();
        female.getBreedOffspring(level, male); // mammals are now pregnant and will give birth in their own time
        mother.setMated(now);
        father.setMated(now);
        if (female instanceof OviparousAnimal && mother.isFertilized()) {
            AgeableMob chick = female.getBreedOffspring(level, female);
            mother.setFertilized(false);
            if (chick != null) {
                chick.setPos(female.position());
                chick.setPersistenceRequired();
                level.addFreshEntity(chick);
            }
        }
    }

    /** Hens lay in the pen, where villagers already look for eggs. */
    public static void layEggs(ServerLevel level, BlockPos pen) {
        for (OviparousAnimal hen : level.getEntitiesOfClass(OviparousAnimal.class, new AABB(pen).inflate(PEN_RADIUS), a -> a.isAlive())) {
            if (hen.getType() != type(EntityType.CHICKEN) || hen.getGender() != Gender.FEMALE || hen.getAgeType() != Age.ADULT || !hen.isReadyForAnimalProduct()) continue;
            hen.setProductsCooldown();
            hen.addUses(1);
            hen.spawnAtLocation(new ItemStack(Items.EGG));
        }
    }

    public static boolean shearable(WoolyAnimal sheep) {
        return sheep.isAlive() && sheep.getAgeType() == Age.ADULT && sheep.isReadyForAnimalProduct();
    }

    /** The shepherd cards and spins the fleece, so the village stores it as wool blocks. */
    public static void shear(WoolyAnimal sheep, VillagerInventory inventory) {
        int fleece = 0;
        for (ItemStack wool : sheep.onSheared(null, ItemStack.EMPTY, sheep.level(), sheep.blockPosition(), 0)) fleece += wool.getCount();
        inventory.add(Items.WHITE_WOOL, fleece);
    }

    /** Villagers tan the hides of animals they slaughter. */
    public static Item butcher(Item item) {
        String id = BuiltInRegistries.ITEM.getKey(item).toString();
        return id.startsWith("tfc:") && id.endsWith("_raw_hide") ? Items.LEATHER : item;
    }

    /** Millenaire's blows are sized for vanilla animals. TFC's have several times the health. */
    public static float blow(float damage, net.minecraft.world.entity.LivingEntity animal) {
        return animal instanceof TFCAnimalProperties ? Math.max(damage, animal.getMaxHealth() * 0.4F) : damage;
    }
}
