package dev.roulette;

import dev.roulette.Challenge.Category;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.stat.Stat;
import net.minecraft.stat.Stats;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.RegistryKey;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.feature.StructureFeature;

import java.util.ArrayList;
import java.util.List;

public final class Challenges {
    public static final List<Challenge> ALL = new ArrayList<>();

    interface Base { long get(ServerPlayerEntity p); }
    interface Test { boolean ok(ServerPlayerEntity p, long baseline, int ticks); }

    static Challenge.Condition cond(Base base, Test test) {
        return new Challenge.Condition() {
            public long baseline(Object p) { return base.get((ServerPlayerEntity) p); }
            public boolean test(Object p, long b, int t) { return test.ok((ServerPlayerEntity) p, b, t); }
        };
    }

    static int count(ServerPlayerEntity p, Item item) {
        int n = 0;
        for (int i = 0; i < p.inventory.size(); i++) {
            if (p.inventory.getStack(i).getItem() == item) n += p.inventory.getStack(i).getCount();
        }
        return n;
    }

    static int stat(ServerPlayerEntity p, Stat<?> s) { return p.getStatHandler().getStat(s); }

    static Challenge.Condition statUp(Stat<?> s) { return cond(p -> stat(p, s), (p, b, t) -> stat(p, s) > b); }

    static Challenge.Condition statAtLeast(Stat<?> s, int amount) { return cond(p -> stat(p, s), (p, b, t) -> stat(p, s) - b >= amount); }

    static Challenge.Condition hasMore(Item item) { return cond(p -> count(p, item), (p, b, t) -> count(p, item) > b); }

    interface Check { boolean ok(ServerPlayerEntity p); }

    static Challenge.Condition state(Check c) { return cond(p -> 0, (p, b, t) -> t > 20 && c.ok(p)); }

    static Challenge.Condition structure(StructureFeature<?> f) {
        return state(p -> p.world instanceof ServerWorld
                && ((ServerWorld) p.world).getStructureAccessor().method_28388(p.getBlockPos(), true, f).hasChildren());
    }

    static Challenge add(String id, String name, String desc, Category c, int d, Challenge.Condition cond) {
        Challenge ch = new Challenge(id, name, desc, c, d, cond);
        ALL.add(ch);
        return ch;
    }

    static void obtain(Item item, String name, int d) {
        add("obtain_" + id(item), "Obtain " + name, "Get " + name + " into your inventory.", Category.OBTAIN, d, hasMore(item));
    }

    static void craft(Item item, String name, int d) {
        add("craft_" + id(item), "Craft " + name, "Craft a " + name + ".", Category.CRAFT, d, statUp(Stats.CRAFTED.getOrCreateStat(item)));
    }

    static void kill(EntityType<?> e, String name, int d) {
        add("kill_" + id(e), "Kill a " + name, "Slay a " + name + ".", Category.KILL, d, statUp(Stats.KILLED.getOrCreateStat(e)));
    }

    static void killedBy(EntityType<?> e, String name, int d) {
        add("die_" + id(e), "Get killed by a " + name, "Let a " + name + " kill you.", Category.DIE, d, statUp(Stats.KILLED_BY.getOrCreateStat(e)));
    }

    static void eat(Item item, String name, int d) {
        add("eat_" + id(item), "Eat " + name, "Eat some " + name + ".", Category.EAT, d, statUp(Stats.USED.getOrCreateStat(item)));
    }

    static Challenge CLASSIC;

    static void extra(String spec, Category c) {
        String[] a = spec.split(":");
        int d = Integer.parseInt(a[1]);
        String n = ExtraList.pretty(a[0]);
        Identifier id = new Identifier(a[0]);
        for (Challenge ch : ALL) if (ch.id.endsWith("_" + a[0]) && ch.category == c) return;
        if (c == Category.KILL) {
            net.minecraft.util.registry.Registry.ENTITY_TYPE.getOrEmpty(id).ifPresent(e -> kill(e, n, d));
            return;
        }
        Item it = net.minecraft.util.registry.Registry.ITEM.getOrEmpty(id).orElse(null);
        if (it == null || it == Items.AIR) return;
        if (c == Category.OBTAIN) obtain(it, n, d);
        else if (c == Category.CRAFT) craft(it, n, d);
        else eat(it, n, d);
    }

    static void dim(RegistryKey<World> key, String name, int d) {
        add("enter_" + key.getValue().getPath(), "Enter the " + name, "Travel to the " + name + ".", Category.DIMENSION, d,
                state(p -> p.world.getRegistryKey() == key));
    }

    static void biome(Biome.Category cat, String name, int d) {
        add("biome_" + cat.getName(), "Find a " + name + " biome", "Stand in a " + name + " biome.", Category.EXPLORE, d,
                state(p -> p.world.getBiome(p.getBlockPos()).getCategory() == cat));
    }

    static String id(Item i) { return net.minecraft.util.registry.Registry.ITEM.getId(i).getPath(); }
    static String id(EntityType<?> e) { return net.minecraft.util.registry.Registry.ENTITY_TYPE.getId(e).getPath(); }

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
        kill(EntityType.ZOMBIE, "Zombie", 1);
        kill(EntityType.SKELETON, "Skeleton", 2);
        kill(EntityType.CREEPER, "Creeper", 2);
        kill(EntityType.SPIDER, "Spider", 1);
        kill(EntityType.ENDERMAN, "Enderman", 3);
        kill(EntityType.COW, "Cow", 1);
        kill(EntityType.CHICKEN, "Chicken", 1);
        kill(EntityType.PIG, "Pig", 1);
        kill(EntityType.SHEEP, "Sheep", 1);
        killedBy(EntityType.ZOMBIE, "Zombie", 1);
        killedBy(EntityType.SKELETON, "Skeleton", 2);
        killedBy(EntityType.CREEPER, "Creeper", 2);
        killedBy(EntityType.SPIDER, "Spider", 2);
        add("find_village", "Find a Village", "Stand inside a village.", Category.STRUCTURE, 2, structure(StructureFeature.VILLAGE));
        add("find_shipwreck", "Find a Shipwreck", "Stand inside a shipwreck.", Category.STRUCTURE, 2, structure(StructureFeature.SHIPWRECK));
        add("find_ruined_portal", "Find a Ruined Portal", "Stand inside a ruined portal.", Category.STRUCTURE, 2, structure(StructureFeature.RUINED_PORTAL));
        add("find_fortress", "Find a Nether Fortress", "Stand inside a nether fortress.", Category.STRUCTURE, 3, structure(StructureFeature.FORTRESS));
        add("find_bastion", "Find a Bastion", "Stand inside a bastion remnant.", Category.STRUCTURE, 3, structure(StructureFeature.BASTION_REMNANT));
        dim(World.NETHER, "Nether", 3);
        dim(World.END, "End", 3);
        eat(Items.BREAD, "Bread", 1);
        eat(Items.APPLE, "an Apple", 1);
        eat(Items.COOKED_BEEF, "Steak", 2);
        eat(Items.COOKED_PORKCHOP, "a Cooked Porkchop", 2);
        eat(Items.ROTTEN_FLESH, "Rotten Flesh", 1);
        add("survive_60", "Survive 60 seconds", "Angry iron golems are coming. Stay alive for 60 seconds!", Category.SURVIVE, 2,
                state0(1200)).onStart = horde(EntityType.IRON_GOLEM, EntityType.IRON_GOLEM, EntityType.IRON_GOLEM, EntityType.IRON_GOLEM);
        add("survive_wolves", "Survive 20 angry wolves", "20 angry wolves are hunting you. Stay alive for 90 seconds!", Category.SURVIVE, 3,
                state0(1800)).onStart = horde(java.util.Collections.nCopies(20, EntityType.WOLF).toArray(new EntityType<?>[0]));
        add("survive_raid", "Survive the Raid", "Ravagers, vindicators and evokers. Stay alive for 2 minutes!", Category.SURVIVE, 3,
                state0(2400)).onStart = horde(EntityType.RAVAGER, EntityType.VINDICATOR, EntityType.VINDICATOR, EntityType.VINDICATOR, EntityType.EVOKER, EntityType.EVOKER, EntityType.PILLAGER, EntityType.PILLAGER);
        add("survive_180", "Survive 3 minutes", "Golems, wolves and a ravager. Stay alive for 3 minutes!", Category.SURVIVE, 3,
                state0(3600)).onStart = horde(EntityType.IRON_GOLEM, EntityType.IRON_GOLEM, EntityType.RAVAGER, EntityType.WOLF, EntityType.WOLF, EntityType.WOLF, EntityType.WOLF, EntityType.WOLF, EntityType.WOLF, EntityType.VINDICATOR, EntityType.VINDICATOR);
        CLASSIC = add("classic", "Classic Speedrun", "Beat the game: kill the Ender Dragon. Deaths don't end the run.", Category.CLASSIC, 3,
                statUp(Stats.KILLED.getOrCreateStat(EntityType.ENDER_DRAGON)));
        for (String s : ExtraList.OBTAIN) extra(s, Category.OBTAIN);
        for (String s : ExtraList.CRAFT) extra(s, Category.CRAFT);
        for (String s : ExtraList.KILL) extra(s, Category.KILL);
        for (String s : ExtraList.EAT) extra(s, Category.EAT);
        add("damage_mob", "Take damage from a mob", "Get hurt by any mob.", Category.DAMAGE, 1,
                state(p -> p.getRecentDamageSource() != null && p.getRecentDamageSource().getAttacker() != null && p.hurtTime > 0));
        add("damage_fall", "Take fall damage", "Fall and get hurt.", Category.DAMAGE, 1,
                state(p -> p.hurtTime > 0 && p.getRecentDamageSource() == net.minecraft.entity.damage.DamageSource.FALL));
        add("damage_10", "Take 5 hearts of damage", "Take 10 total damage.", Category.DAMAGE, 2,
                statAtLeast(Stats.CUSTOM.getOrCreateStat(Stats.DAMAGE_TAKEN), 100));
        add("reach_y100", "Climb to Y 100", "Reach height Y=100 or higher.", Category.EXPLORE, 1, state(p -> p.getY() >= 100));
        add("reach_y12", "Dig down to Y 12", "Reach Y=12 or lower in the Overworld.", Category.EXPLORE, 2,
                state(p -> p.getY() <= 12 && p.world.getRegistryKey() == World.OVERWORLD));
        add("sprint_500", "Sprint 500 blocks", "Sprint a total of 500 blocks.", Category.EXPLORE, 2,
                statAtLeast(Stats.CUSTOM.getOrCreateStat(Stats.SPRINT_ONE_CM), 50000));
        add("sleep", "Sleep in a bed", "Sleep in any bed.", Category.EXPLORE, 2, statUp(Stats.CUSTOM.getOrCreateStat(Stats.SLEEP_IN_BED)));
        biome(Biome.Category.DESERT, "Desert", 2);
        biome(Biome.Category.OCEAN, "Ocean", 1);
        biome(Biome.Category.JUNGLE, "Jungle", 3);
        biome(Biome.Category.SWAMP, "Swamp", 2);
    }

    static Challenge.Condition state0(int ticks) { return cond(p -> 0, (p, b, t) -> t >= ticks && p.isAlive()); }

    /** Spawns the given hostile mobs in a ring ~10 blocks around the player, targeting them. */
    static java.util.function.Consumer<Object> horde(EntityType<?>... types) {
        return o -> {
            ServerPlayerEntity p = (ServerPlayerEntity) o;
            ServerWorld w = p.getServerWorld();
            for (int i = 0; i < types.length; i++) {
                double a = Math.PI * 2 * i / types.length;
                int x = (int) Math.floor(p.getX() + Math.cos(a) * 10), z = (int) Math.floor(p.getZ() + Math.sin(a) * 10);
                int y = w.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
                net.minecraft.entity.Entity e = types[i].create(w);
                if (e == null) continue;
                e.refreshPositionAndAngles(x + 0.5, y, z + 0.5, 0, 0);
                if (e instanceof net.minecraft.entity.mob.MobEntity) {
                    net.minecraft.entity.mob.MobEntity m = (net.minecraft.entity.mob.MobEntity) e;
                    m.initialize(w, w.getLocalDifficulty(m.getBlockPos()), net.minecraft.entity.SpawnReason.EVENT, null, null);
                    m.setTarget(p);
                    if (m instanceof net.minecraft.entity.mob.Angerable) ((net.minecraft.entity.mob.Angerable) m).chooseRandomAngerTime();
                }
                w.spawnEntity(e);
            }
        };
    }

    static void register() {
        RunManager.challenges = ALL;
        RunManager.deathCounter = p -> stat((ServerPlayerEntity) p, Stats.CUSTOM.getOrCreateStat(Stats.DEATHS));
    }

    static Challenge byId(String id) {
        for (Challenge c : ALL) if (c.id.equals(id)) return c;
        return null;
    }

    private Challenges() {}
}
