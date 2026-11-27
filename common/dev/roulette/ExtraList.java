package dev.roulette;

/** Extra challenge ids (vanilla registry paths) shared by both versions; ids missing in a version are skipped. Format "id:difficulty". */
public final class ExtraList {
    public static final String[] OBTAIN = {
        "emerald:2", "lapis_lazuli:2", "redstone:2", "quartz:2", "netherite_scrap:3", "ancient_debris:3", "glowstone_dust:2",
        "magma_cream:3", "ghast_tear:3", "slime_ball:2", "honeycomb:2", "ink_sac:1", "glow_ink_sac:2", "feather:1", "leather:1",
        "egg:1", "bone:1", "gunpowder:2", "spider_eye:1", "rabbit_hide:2", "rabbit_foot:3", "prismarine_shard:3", "nautilus_shell:3",
        "heart_of_the_sea:3", "name_tag:3", "saddle:3", "trident:3", "totem_of_undying:3", "enchanted_golden_apple:3", "elytra:3",
        "shulker_shell:3", "dragon_breath:3", "chorus_fruit:3", "nether_wart:2", "crying_obsidian:2", "gilded_blackstone:3",
        "blackstone:2", "basalt:2", "soul_sand:2", "netherrack:1", "end_stone:3", "ice:2", "packed_ice:3", "blue_ice:3", "snowball:1",
        "clay_ball:1", "sugar_cane:1", "cactus:2", "bamboo:2", "cocoa_beans:2", "sweet_berries:2", "melon_slice:2", "pumpkin:1",
        "brown_mushroom:1", "red_mushroom:1", "cobweb:2", "lily_pad:2", "vine:1", "sponge:3", "wet_sponge:3", "mossy_cobblestone:2",
        "tnt:3", "music_disc_cat:3", "amethyst_shard:2", "copper_ingot:1", "raw_iron:1", "raw_gold:2", "pointed_dripstone:2",
        "glow_berries:2", "axolotl_bucket:3", "tadpole_bucket:2", "echo_shard:3", "disc_fragment_5:3", "sculk_sensor:3", "goat_horn:3",
        "turtle_scute:3", "armadillo_scute:2", "breeze_rod:3", "trial_key:3", "heavy_core:3", "mace:3", "sniffer_egg:3", "pitcher_pod:3",
        "torchflower_seeds:3", "brush:2", "suspicious_stew:2", "cod_bucket:2", "pufferfish:2", "tropical_fish:2", "salmon:2", "experience_bottle:3"
    };
    public static final String[] CRAFT = {
        "diamond_pickaxe:3", "diamond_sword:3", "iron_sword:2", "golden_apple:3", "bow:2", "crossbow:2", "fishing_rod:2", "compass:2",
        "clock:2", "map:2", "anvil:3", "enchanting_table:3", "brewing_stand:3", "blast_furnace:2", "smoker:2", "jukebox:3", "piston:2",
        "sticky_piston:3", "hopper:2", "minecart:2", "rail:2", "boat:1", "oak_boat:1", "lead:3", "painting:2", "bookshelf:2", "cake:3",
        "pumpkin_pie:2", "cookie:2", "golden_carrot:3", "ender_eye:3", "beacon:3", "respawn_anchor:3", "lodestone:3", "spyglass:2",
        "lantern:2", "campfire:1", "scaffolding:2", "loom:1", "composter:1", "shears:1", "flint_and_steel:1", "iron_chestplate:2",
        "iron_helmet:2", "iron_boots:2", "golden_helmet:2", "netherite_ingot:3", "recovery_compass:3", "crafter:3", "wolf_armor:3"
    };
    public static final String[] KILL = {
        "witch:2", "slime:2", "drowned:2", "husk:2", "stray:2", "zombie_villager:2", "cave_spider:2", "silverfish:2", "phantom:3",
        "blaze:3", "ghast:3", "magma_cube:2", "wither_skeleton:3", "piglin:2", "hoglin:3", "zoglin:3", "piglin_brute:3", "pillager:2",
        "vindicator:3", "evoker:3", "ravager:3", "guardian:3", "shulker:3", "endermite:3", "squid:1", "glow_squid:2", "rabbit:2",
        "horse:2", "llama:2", "fox:2", "bee:2", "goat:2", "polar_bear:3", "panda:3", "turtle:2", "dolphin:2", "cod:1", "salmon:1",
        "strider:2", "iron_golem:3", "snow_golem:2", "breeze:3", "bogged:2", "creaking:3", "ender_dragon:3"
    };
    public static final String[] EAT = {
        "cooked_chicken:1", "cooked_mutton:1", "baked_potato:1", "carrot:1", "potato:1", "beetroot:1", "beetroot_soup:2",
        "mushroom_stew:2", "rabbit_stew:3", "cooked_cod:1", "cooked_salmon:2", "dried_kelp:2", "honey_bottle:2", "chorus_fruit:3",
        "spider_eye:2", "poisonous_potato:2", "golden_carrot:3", "cookie:2", "pumpkin_pie:2", "sweet_berries:1", "glow_berries:2",
        "melon_slice:1", "raw_beef:1"
    };

    /** "diamond_sword" -> "Diamond Sword" */
    public static String pretty(String id) {
        StringBuilder b = new StringBuilder();
        for (String w : id.split("_")) if (!w.isEmpty()) b.append(b.length() > 0 ? " " : "").append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        return b.toString();
    }

    private ExtraList() {}
}
