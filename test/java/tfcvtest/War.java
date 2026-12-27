package tfcvtest;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.*;
import net.minecraft.commands.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import org.millenaire.combat.raid.RaidManager;
import org.millenaire.culture.*;
import org.millenaire.entity.MillVillager;
import org.millenaire.village.*;

/** Raids and diplomacy, seen from outside. Villages are numbered as "tfcv war" lists them. */
final class War {
    static List<Village> all(ServerLevel l) { var v = new ArrayList<>(VillageSavedData.get(l).getVillageManager().getAllVillages()); v.sort(Comparator.comparing(a -> a.getCenter().getX() * 100000L + a.getCenter().getZ())); return v; }
    static int say(CommandSourceStack s, String m) { s.sendSuccess(() -> Component.literal(m), false); return 1; }
    static String name(Village v) { return v.getVillageName() + " (" + v.getVillageTypeId().getPath() + ")"; }
    static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, Integer> num(String n) { return Commands.argument(n, IntegerArgumentType.integer()); }
    static int g(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, String n) { return IntegerArgumentType.getInteger(c, n); }

    static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("war").executes(c -> { ServerLevel l = c.getSource().getServer().overworld(); StringBuilder b = new StringBuilder("time " + l.getDayTime()); int i = 0; var all = all(l);
            for (Village v : all) { int alive = 0, dead = 0, clones = 0, away = 0; for (var r : v.getVillagerRecords().values()) { if (r.isRaidingVillage()) { clones++; continue; } if (r.isKilled()) dead++; else alive++; if (r.isAwayRaiding()) away++; }
                StringBuilder rel = new StringBuilder(); for (int j = 0; j < all.size(); j++) { Integer x = v.getRelations().get(all.get(j).getId()); if (x != null) rel.append(' ').append(j).append(':').append(x); }
                b.append("\n#").append(i++).append(' ').append(name(v)).append(" at ").append(v.getCenter().toShortString()).append(" raid ").append(v.getVillageRaidingStrength()).append(" defend ").append(v.getVillageDefendingStrength()).append(" attackers ").append(v.getVillageAttackerStrength())
                 .append(" | alive ").append(alive).append(" dead ").append(dead).append(" away ").append(away).append(" raiders here ").append(clones).append(" | attacked ").append(v.isUnderAttack()).append(" locked ").append(v.areChestsLocked()).append(" target ").append(v.getRaidTarget() == null ? "-" : "" + index(all, v.getRaidTarget())).append(" planned ").append(v.getRaidPlanningStart()).append(" started ").append(v.getRaidStart())
                 .append(" | did ").append(v.getRaidsPerformed()).append(" suffered ").append(v.getRaidsSuffered()).append(" | relations").append(rel); }
            return say(c.getSource(), b.toString()); }));
        root.then(Commands.literal("arms").executes(c -> { var l = c.getSource().getServer().overworld(); var made = new HashMap<net.minecraft.world.item.Item, Integer>(); for (var r : l.getRecipeManager().getRecipes()) { try { var o = r.getResultItem(l.registryAccess()); if (!o.isEmpty()) made.merge(o.getItem(), 1, Integer::sum); } catch (Throwable e) { } } StringBuilder b = new StringBuilder();
            for (var i : BuiltInRegistries.ITEM) { String id = BuiltInRegistries.ITEM.getKey(i).toString(); if (!id.matches("(tfc|tfg|millenaire|minecraft):.*(sword|axe|mace|javelin|knife|hoe|shovel|hammer|scimitar|tachi|trident|ulu|pick).*") || id.matches(".*(_head|_blade|blueprint|mold|unfinished|shard).*")) continue; double d = org.millenaire.combat.CombatHelper.weaponDamage(new net.minecraft.world.item.ItemStack(i)); if (d > 0) b.append(id).append(' ').append(Math.round(d * 10) / 10.0).append(" recipes ").append(made.getOrDefault(i, 0)).append('\n'); }
            return say(c.getSource(), b.toString()); }));
        root.then(Commands.literal("fighters").then(num("v").executes(c -> { ServerLevel l = c.getSource().getServer().overworld(); Village v = all(l).get(g(c, "v")); BlockPos d = RaidManager.resolveDefendingPos(v); StringBuilder b = new StringBuilder("defending " + d.toShortString());
            for (var r : v.getVillagerRecords().values()) { VillagerType t = ModCultures.getVillagerType(r.getVillagerTypeId()); if (t == null || !(r.isRaidingVillage() || t.isHelpInAttacks())) continue; b.append('\n').append(r.isRaidingVillage() ? "RAIDER " : "guard  ").append(r.getVillagerTypeId().getPath()).append(" str ").append(r.getMilitaryStrength());
                if (r.isKilled()) { b.append(" KILLED"); continue; } if (!(l.getEntity(r.getUuid()) instanceof MillVillager m)) { b.append(" not here"); continue; }
                b.append(" hp ").append(Math.round(m.getHealth())).append('/').append(Math.round(m.getMaxHealth())).append(" holds ").append(BuiltInRegistries.ITEM.getKey(m.getMainHandItem().getItem()).getPath()).append(" hits ").append(m.getAttackStrength()).append(" dist ").append(Math.round(Math.sqrt(m.blockPosition().distSqr(d)))).append(" at ").append(m.blockPosition().toShortString()).append(" target ").append(m.getAttackTarget() == null ? "-" : m.getAttackTarget() instanceof MillVillager o ? o.getVillagerTypeId().getPath() : m.getAttackTarget().getName().getString()); 
                StringBuilder armour = new StringBuilder(); for (var a : m.getArmorSlots()) if (!a.isEmpty()) armour.append(' ').append(BuiltInRegistries.ITEM.getKey(a.getItem()).getPath()); if (armour.length() > 0) b.append(" wears").append(armour); }
            return say(c.getSource(), b.toString()); })));
        root.then(Commands.literal("relation").then(num("a").then(num("b").then(num("value").executes(c -> { ServerLevel l = c.getSource().getServer().overworld(); var all = all(l); Village a = all.get(g(c, "a")), b = all.get(g(c, "b")); int now = a.getRelations().getOrDefault(b.getId(), 0); a.adjustRelationSymmetric(l, b.getId(), g(c, "value") - now, false); return say(c.getSource(), name(a) + " -> " + a.getRelations().get(b.getId()) + ", back " + b.getRelations().get(a.getId())); })))));
        root.then(Commands.literal("plan").then(num("a").then(num("tries").executes(c -> { ServerLevel l = c.getSource().getServer().overworld(); var all = all(l); Village a = all.get(g(c, "a")); int n = 0, max = g(c, "tries"); while (n < max && a.getRaidTarget() == null) { RaidManager.attemptPlanNewRaid(a, l); n++; } return say(c.getSource(), name(a) + " after " + n + " tries: " + (a.getRaidTarget() == null ? "no raid" : "plans to raid #" + index(all, a.getRaidTarget()) + " " + name(all.get(index(all, a.getRaidTarget()))))); }))));
        root.then(Commands.literal("drift").then(num("a").then(num("nights").executes(c -> { ServerLevel l = c.getSource().getServer().overworld(); var all = all(l); Village a = all.get(g(c, "a")); String before = a.getRelations().values().toString(); for (int i = 0; i < g(c, "nights"); i++) VillageDiplomacyHelper.performNightlyDiplomacyDrift(l, a); return say(c.getSource(), name(a) + " " + before + " -> " + a.getRelations().values()); }))));
        root.then(Commands.literal("talk").then(num("a").then(num("b").then(num("praise").executes(c -> { ServerLevel l = c.getSource().getServer().overworld(); var all = all(l); Village a = all.get(g(c, "a")), b = all.get(g(c, "b")); var p = org.millenaire.test.TestPlayerManager.get(); var rep = PlayerCultureReputation.get(l); int r0 = a.getRelations().getOrDefault(b.getId(), 0), p0 = rep.getDiplomacyPoints(p.getUUID(), a.getId()); DiplomacyHelper.performDiplomacy(l, p, a, b.getId(), g(c, "praise") > 0); return say(c.getSource(), "reputation " + a.getCombinedReputation(l, p.getUUID()) + " points " + p0 + " -> " + rep.getDiplomacyPoints(p.getUUID(), a.getId()) + " relation " + r0 + " -> " + a.getRelations().getOrDefault(b.getId(), 0)); })))));
        root.then(Commands.literal("esteem").then(num("a").then(num("value").executes(c -> { ServerLevel l = c.getSource().getServer().overworld(); Village a = all(l).get(g(c, "a")); var p = org.millenaire.test.TestPlayerManager.get(); a.adjustReputation(l, p.getUUID(), g(c, "value")); VillageDiplomacyHelper.regenerateDiplomacyPointsForPlayers(l, a); return say(c.getSource(), "reputation " + a.getCombinedReputation(l, p.getUUID()) + " points " + PlayerCultureReputation.get(l).getDiplomacyPoints(p.getUUID(), a.getId())); }))));
    }
    static int index(List<Village> all, VillageId id) { for (int i = 0; i < all.size(); i++) if (all.get(i).getId().equals(id)) return i; return -1; }
}
