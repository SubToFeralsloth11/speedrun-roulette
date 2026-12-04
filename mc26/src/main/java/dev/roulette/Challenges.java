package dev.roulette;

import dev.roulette.Challenge.Category;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** 26.2 challenge list; mirrors the 1.16.1 list. */
public final class Challenges {
    public static final List<Challenge> ALL = new ArrayList<>();

    interface Base { long get(ServerPlayer p); }
    interface Test { boolean ok(ServerPlayer p, long baseline, int ticks); }
    interface Check { boolean ok(ServerPlayer p); }

    static Challenge.Condition cond(Base base, Test test) {
        return new Challenge.Condition() {
            public long baseline(Object p) { return base.get((ServerPlayer) p); }
            public boolean test(Object p, long b, int t) { return test.ok((ServerPlayer) p, b, t); }
        };
    }

    static int count(ServerPlayer p, Item item) {
        int n = 0;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(item)) n += inv.getItem(i).getCount();
        return n;
    }

    static int stat(ServerPlayer p, Stat<?> s) { return p.getStats().getValue(s); }
    static Challenge.Condition statUp(Stat<?> s) { return cond(p -> stat(p, s), (p, b, t) -> stat(p, s) > b); }
    static Challenge.Condition statAtLeast(Stat<?> s, int amount) { return cond(p -> stat(p, s), (p, b, t) -> stat(p, s) - b >= amount); }
    static Challenge.Condition hasMore(Item item) { return cond(p -> count(p, item), (p, b, t) -> count(p, item) > b); }
    static Challenge.Condition state(Check c) { return cond(p -> 0, (p, b, t) -> t > 20 && c.ok(p)); }
    static Challenge.Condition state0(int ticks) { return cond(p -> 0, (p, b, t) -> t >= ticks && p.isAlive()); }

    static Challenge.Condition structure(Predicate<Holder<Structure>> f) {
        return state(p -> p.level().structureManager().getStructureWithPieceAt(p.blockPosition(), f).isValid());
    }
    static Predicate<Holder<Structure>> tag(TagKey<Structure> t) { return h -> h.is(t); }
    static Predicate<Holder<Structure>> key(ResourceKey<Structure> k) { return h -> h.is(k); }

    static Challenge add(String id, String name, String desc, Category c, int d, Challenge.Condition cond) {
        Challenge ch = new Challenge(id, name, desc, c, d, cond);
        ALL.add(ch);
        return ch;
    }
    static String id(Item i) { return BuiltInRegistries.ITEM.getKey(i).getPath(); }
    static String id(EntityType<?> e) { return BuiltInRegistries.ENTITY_TYPE.getKey(e).getPath(); }

    static void obtain(Item item, String name, int d) { ALL.add(obtainOf(item, name, d)); }
    static void craft(Item item, String name, int d) { add("craft_" + id(item), "Craft " + name, "Craft a " + name + ".", Category.CRAFT, d, statUp(Stats.ITEM_CRAFTED.get(item))); }
    static void kill(EntityType<?> e, String name, int d) { ALL.add(killOf(e, name, d)); }
    static void killedBy(EntityType<?> e, String name, int d) { ALL.add(killedByOf(e, name, d)); }

    /** Challenge factories that do not touch {@link #ALL}; also used by the custom picker. */
    static Challenge obtainOf(Item item, String name, int d) { return new Challenge("obtain_" + id(item), "Obtain " + name, "Get " + name + " into your inventory.", Category.OBTAIN, d, hasMore(item)); }
    static Challenge killOf(EntityType<?> e, String name, int d) { return new Challenge("kill_" + id(e), "Kill a " + name, "Slay a " + name + ".", Category.KILL, d, statUp(Stats.ENTITY_KILLED.get(e))); }
    static Challenge killedByOf(EntityType<?> e, String name, int d) { return new Challenge("die_" + id(e), "Get killed by a " + name, "Let a " + name + " kill you.", Category.DIE, d, statUp(Stats.ENTITY_KILLED_BY.get(e))); }
    static void eat(Item item, String name, int d) { add("eat_" + id(item), "Eat " + name, "Eat some " + name + ".", Category.EAT, d, statUp(Stats.ITEM_USED.get(item))); }
    static void dim(ResourceKey<Level> key, String name, int d) {
        add("enter_" + key.identifier().getPath(), "Enter the " + name, "Travel to the " + name + ".", Category.DIMENSION, d, state(p -> p.level().dimension() == key));
    }
    static Stat<Identifier> custom(Identifier id) { return Stats.CUSTOM.get(id); }

    static {
        obtain(Items.DIAMOND, "a Diamond", 3);
        obtain(Items.IRON_INGOT, "an Iron Ingot", 2);
        obtain(Items.OBSIDIAN, "Obsidian", 3);
        obtain(Items.ENDER_PEARL, "an Ender Pearl", 3);
        obtain(Items.GOLDEN_APPLE, "a Golden Apple", 3);
        obtain(Items.BOW, "a Bow", 2);
        obtain(Items.FLINT, "Flint", 1);
        obtain(Items.COAL, "Coal", 1);
        obtain(Items.WHEAT_SEEDS, "Wheat Seeds", 1);
        obtain(Items.GOLD_INGOT, "a Gold Ingot", 2);
        obtain(Items.SAND, "a Sand block", 1);
        obtain(Items.STRING, "String", 1);
        obtain(Items.BLAZE_ROD, "a Blaze Rod", 3);
        obtain(Items.WATER_BUCKET, "a Water Bucket", 2);
        craft(Items.CRAFTING_TABLE, "Crafting Table", 1);
        craft(Items.SHIELD, "Shield", 2);
        craft(Items.FURNACE, "Furnace", 1);
        craft(Items.STONE_PICKAXE, "Stone Pickaxe", 1);
        craft(Items.IRON_PICKAXE, "Iron Pickaxe", 2);
        craft(Items.BUCKET, "Bucket", 2);
        craft(Items.BREAD, "Bread", 1);
        craft(Items.TORCH, "Torch", 1);
        craft(Items.CHEST, "Chest", 1);
        kill(EntityTypes.ZOMBIE, "Zombie", 1);
        kill(EntityTypes.SKELETON, "Skeleton", 2);
        kill(EntityTypes.CREEPER, "Creeper", 2);
        kill(EntityTypes.SPIDER, "Spider", 1);
        kill(EntityTypes.ENDERMAN, "Enderman", 3);
        kill(EntityTypes.COW, "Cow", 1);
        kill(EntityTypes.CHICKEN, "Chicken", 1);
        kill(EntityTypes.PIG, "Pig", 1);
        kill(EntityTypes.SHEEP, "Sheep", 1);
        killedBy(EntityTypes.ZOMBIE, "Zombie", 1);
        killedBy(EntityTypes.SKELETON, "Skeleton", 2);
        killedBy(EntityTypes.CREEPER, "Creeper", 2);
        killedBy(EntityTypes.SPIDER, "Spider", 2);
        add("find_village", "Find a Village", "Stand inside a village.", Category.STRUCTURE, 2, structure(tag(StructureTags.VILLAGE)));
        add("find_shipwreck", "Find a Shipwreck", "Stand inside a shipwreck.", Category.STRUCTURE, 2, structure(tag(StructureTags.SHIPWRECK)));
        add("find_ruined_portal", "Find a Ruined Portal", "Stand inside a ruined portal.", Category.STRUCTURE, 2, structure(tag(StructureTags.RUINED_PORTAL)));
        add("find_fortress", "Find a Nether Fortress", "Stand inside a nether fortress.", Category.STRUCTURE, 3, structure(key(BuiltinStructures.FORTRESS)));
        add("find_bastion", "Find a Bastion", "Stand inside a bastion remnant.", Category.STRUCTURE, 3, structure(key(BuiltinStructures.BASTION_REMNANT)));
        dim(Level.NETHER, "Nether", 3);
        dim(Level.END, "End", 3);
        eat(Items.BREAD, "Bread", 1);
        eat(Items.APPLE, "an Apple", 1);
        eat(Items.COOKED_BEEF, "Steak", 2);
        eat(Items.COOKED_PORKCHOP, "a Cooked Porkchop", 2);
        eat(Items.ROTTEN_FLESH, "Rotten Flesh", 1);
        add("survive_60", "Survive 60 seconds", "Angry iron golems are coming. Stay alive for 60 seconds!", Category.SURVIVE, 2,
                state0(1200)).onStart = horde(EntityTypes.IRON_GOLEM, EntityTypes.IRON_GOLEM, EntityTypes.IRON_GOLEM, EntityTypes.IRON_GOLEM);
        add("survive_wolves", "Survive 20 angry wolves", "20 angry wolves are hunting you. Stay alive for 90 seconds!", Category.SURVIVE, 3,
                state0(1800)).onStart = horde(java.util.Collections.nCopies(20, EntityTypes.WOLF).toArray(new EntityType<?>[0]));
        add("survive_raid", "Survive the Raid", "Ravagers, vindicators and evokers. Stay alive for 2 minutes!", Category.SURVIVE, 3,
                state0(2400)).onStart = horde(EntityTypes.RAVAGER, EntityTypes.VINDICATOR, EntityTypes.VINDICATOR, EntityTypes.VINDICATOR, EntityTypes.EVOKER, EntityTypes.EVOKER, EntityTypes.PILLAGER, EntityTypes.PILLAGER);
        add("survive_warden", "Survive the Warden", "A Warden hunts you. Stay alive for 60 seconds!", Category.SURVIVE, 3,
                state0(1200)).onStart = horde(EntityTypes.WARDEN);
        add("survive_180", "Survive 3 minutes", "Golems, wolves and a ravager. Stay alive for 3 minutes!", Category.SURVIVE, 3,
                state0(3600)).onStart = horde(EntityTypes.IRON_GOLEM, EntityTypes.IRON_GOLEM, EntityTypes.RAVAGER, EntityTypes.WOLF, EntityTypes.WOLF, EntityTypes.WOLF, EntityTypes.WOLF, EntityTypes.WOLF, EntityTypes.WOLF, EntityTypes.VINDICATOR, EntityTypes.VINDICATOR);
        CLASSIC = add("classic", "Classic Speedrun", "Beat the game: kill the Ender Dragon. Deaths don't end the run.", Category.CLASSIC, 3,
                statUp(Stats.ENTITY_KILLED.get(EntityTypes.ENDER_DRAGON)));
        for (String s : ExtraList.OBTAIN) extra(s, Category.OBTAIN);
        for (String s : ExtraList.CRAFT) extra(s, Category.CRAFT);
        for (String s : ExtraList.KILL) extra(s, Category.KILL);
        for (String s : ExtraList.EAT) extra(s, Category.EAT);
        add("damage_mob", "Take damage from a mob", "Get hurt by any mob.", Category.DAMAGE, 1,
                state(p -> p.hurtTime > 0 && p.getLastDamageSource() != null && p.getLastDamageSource().getEntity() != null));
        add("damage_fall", "Take fall damage", "Fall and get hurt.", Category.DAMAGE, 1,
                state(p -> { DamageSource s = p.getLastDamageSource(); return p.hurtTime > 0 && s != null && s.is(DamageTypes.FALL); }));
        add("damage_10", "Take 5 hearts of damage", "Take 10 total damage.", Category.DAMAGE, 2, statAtLeast(custom(Stats.DAMAGE_TAKEN), 100));
        add("reach_y100", "Climb to Y 100", "Reach height Y=100 or higher.", Category.EXPLORE, 1, state(p -> p.getY() >= 100));
        add("reach_y12", "Dig down to Y 12", "Reach Y=12 or lower in the Overworld.", Category.EXPLORE, 2,
                state(p -> p.getY() <= 12 && p.level().dimension() == Level.OVERWORLD));
        add("sprint_500", "Sprint 500 blocks", "Sprint a total of 500 blocks.", Category.EXPLORE, 2, statAtLeast(custom(Stats.SPRINT_ONE_CM), 50000));
        add("sleep", "Sleep in a bed", "Sleep in any bed.", Category.EXPLORE, 2, statUp(custom(Stats.SLEEP_IN_BED)));
        add("biome_desert", "Find a Desert biome", "Stand in a Desert biome.", Category.EXPLORE, 2, state(p -> p.level().getBiome(p.blockPosition()).is(Biomes.DESERT)));
        add("biome_ocean", "Find a Ocean biome", "Stand in a Ocean biome.", Category.EXPLORE, 1, state(p -> p.level().getBiome(p.blockPosition()).is(BiomeTags.IS_OCEAN)));
        add("biome_jungle", "Find a Jungle biome", "Stand in a Jungle biome.", Category.EXPLORE, 3, state(p -> p.level().getBiome(p.blockPosition()).is(BiomeTags.IS_JUNGLE)));
        add("biome_swamp", "Find a Swamp biome", "Stand in a Swamp biome.", Category.EXPLORE, 2,
                state(p -> p.level().getBiome(p.blockPosition()).is(Biomes.SWAMP) || p.level().getBiome(p.blockPosition()).is(Biomes.MANGROVE_SWAMP)));
    }

    static Challenge CLASSIC;

    static void extra(String spec, Category c) {
        String[] a = spec.split(":");
        int d = Integer.parseInt(a[1]);
        String n = ExtraList.pretty(a[0]);
        Identifier id = Identifier.withDefaultNamespace(a[0]);
        for (Challenge ch : ALL) if (ch.id.endsWith("_" + a[0]) && ch.category == c) return;
        if (c == Category.KILL) {
            var e = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
            if (e.isPresent()) kill(e.get(), n, d);
            return;
        }
        var it = BuiltInRegistries.ITEM.getOptional(id);
        if (it.isEmpty() || it.get() == Items.AIR) return;
        if (c == Category.OBTAIN) obtain(it.get(), n, d);
        else if (c == Category.CRAFT) craft(it.get(), n, d);
        else eat(it.get(), n, d);
    }

    /** Spawns the given hostile mobs in a ring ~10 blocks around the player, targeting them. */
    static java.util.function.Consumer<Object> horde(EntityType<?>... types) {
        return o -> {
            ServerPlayer p = (ServerPlayer) o;
            var w = p.level();
            for (int i = 0; i < types.length; i++) {
                double a = Math.PI * 2 * i / types.length;
                int x = (int) Math.floor(p.getX() + Math.cos(a) * 10), z = (int) Math.floor(p.getZ() + Math.sin(a) * 10);
                int y = w.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                var e = types[i].create(w, net.minecraft.world.entity.EntitySpawnReason.EVENT);
                if (e == null) continue;
                e.snapTo(x + 0.5, y, z + 0.5, 0, 0);
                if (e instanceof net.minecraft.world.entity.Mob m) {
                    m.finalizeSpawn(w, w.getCurrentDifficultyAt(m.blockPosition()), net.minecraft.world.entity.EntitySpawnReason.EVENT, null);
                    m.setTarget(p);
                    if (m instanceof net.minecraft.world.entity.NeutralMob n) n.startPersistentAngerTimer();
                    if (m instanceof net.minecraft.world.entity.monster.warden.Warden wd) wd.increaseAngerAt(p, 150, false);
                }
                w.addFreshEntity(e);
            }
        };
    }

    static void register() {
        RunManager.challenges = ALL;
        RunManager.deathCounter = p -> stat((ServerPlayer) p, custom(Stats.DEATHS));
    }

    private Challenges() {}
}
