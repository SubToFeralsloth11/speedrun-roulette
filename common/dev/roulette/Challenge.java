package dev.roulette;

/** A roulette challenge. Version-independent: conditions receive the server player as Object. */
public final class Challenge {
    public enum Category {
        OBTAIN("Obtain", 0xFF4FA8FF), CRAFT("Craft", 0xFFFFA726), KILL("Kill", 0xFFFF4D4D),
        DIE("Be Killed", 0xFFC062FF), STRUCTURE("Structure", 0xFF5CFF7A), DIMENSION("Dimension", 0xFFFF2E63),
        EAT("Eat", 0xFFFFE04D), SURVIVE("Survive", 0xFF2EE6D6), DAMAGE("Damage", 0xFFFF6EC7), EXPLORE("Explore", 0xFF7B7BFF), CLASSIC("Classic", 0xFFFFD700);
        public final String label; public final int color;
        Category(String l, int c) { label = l; color = c; }
    }

    /** baseline is captured when the challenge starts; test returns true once completed. */
    public interface Condition {
        long baseline(Object player);
        boolean test(Object player, long baseline, int ticks);
    }

    public final String id, name, description;
    public final Category category;
    public final int difficulty; // 1 easy .. 3 hard
    public final Condition condition;
    /** Optional action when the challenge becomes active (e.g. spawn mobs for survive challenges). */
    public java.util.function.Consumer<Object> onStart;

    public Challenge(String id, String name, String description, Category category, int difficulty, Condition condition) {
        this.id = id; this.name = name; this.description = description;
        this.category = category; this.difficulty = difficulty; this.condition = condition;
    }
}
