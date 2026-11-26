package dev.roulette;

import net.minecraft.server.network.ServerPlayerEntity;

public final class Challenge {
    public enum Category {
        OBTAIN("Obtain", 0xFF55AAFF), CRAFT("Craft", 0xFFFFAA00), KILL("Kill", 0xFFFF5555),
        DIE("Be Killed", 0xFFAA00AA), STRUCTURE("Find Structure", 0xFF55FF55), DIMENSION("Dimension", 0xFFAA0000),
        EAT("Eat", 0xFFFFFF55), SURVIVE("Survive", 0xFF00AAAA), DAMAGE("Take Damage", 0xFFFF55FF), EXPLORE("Explore", 0xFF5555FF);
        public final String label; public final int color;
        Category(String l, int c) { label = l; color = c; }
    }

    /** baseline is captured when the challenge starts; test returns true once completed. */
    public interface Condition {
        long baseline(ServerPlayerEntity p);
        boolean test(ServerPlayerEntity p, long baseline, int ticks);
    }

    public final String id, name, description;
    public final Category category;
    public final int difficulty; // 1 easy .. 3 hard
    public final Condition condition;

    public Challenge(String id, String name, String description, Category category, int difficulty, Condition condition) {
        this.id = id; this.name = name; this.description = description;
        this.category = category; this.difficulty = difficulty; this.condition = condition;
    }
}
