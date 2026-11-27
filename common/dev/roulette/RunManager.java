package dev.roulette;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToIntFunction;

/** Run state. Mutated only on the integrated server thread; read by the client HUD. */
public final class RunManager {
    /** WAITING: challenge finished, waiting for the player to ask for the next one (auto-next off). */
    public enum State { IDLE, SPINNING, ACTIVE, WAITING, ENDED }
    public static final int SPIN_TICKS = 90; // 4.5s; client animation lands at 4.0s
    public static final int TARGET_INDEX = 34;

    /** Set by the version layer: list of all challenges and the player's death counter. */
    public static List<Challenge> challenges = Collections.emptyList();
    public static ToIntFunction<Object> deathCounter = p -> 0;

    public static volatile boolean modEnabled = true;
    public static volatile boolean autoNext = false;
    public static volatile int hudMode; // 0 top-left, 1 top-right, 2 hidden
    public static volatile State state = State.IDLE;
    public static volatile boolean paused;
    public static volatile Challenge current;
    public static volatile int completed, runTicks, spinId, completeId, endId;
    public static volatile boolean newBest;
    /** Time the last completed challenge took, and whether it beat that challenge's best. */
    public static volatile int lastChallengeTicks;
    public static volatile boolean lastWasBest;
    public static volatile List<Challenge> spinStrip = Collections.emptyList();
    public static final List<String> history = Collections.synchronizedList(new ArrayList<>());
    public static final EnumSet<Challenge.Category> enabled = EnumSet.allOf(Challenge.Category.class);
    /** Fastest completion per challenge id, in ticks. */
    public static final Map<String, Integer> bestTimes = new ConcurrentHashMap<>();
    public static volatile String endReason = "";
    public static volatile int bestCompleted, bestTicks;
    public static volatile int challengeTicks;

    private static int spinLeft;
    private static long baseline, deathBase;
    private static final Random rng = new Random();

    /** Starts a new run; forced may be null for a random first challenge. */
    public static void start(Object p, Challenge forced) {
        completed = 0; runTicks = 0; paused = false; history.clear(); endReason = ""; newBest = false;
        current = null;
        deathBase = deathCounter.applyAsInt(p);
        spin(forced);
    }

    /** F6: next challenge while waiting, otherwise start a new run. */
    public static void startOrNext(Object p) {
        if (state == State.WAITING) next(p);
        else start(p, null);
    }

    public static void next(Object p) {
        if (state != State.WAITING) return;
        deathBase = deathCounter.applyAsInt(p);
        spin(null);
    }

    /** Pick a specific challenge: replaces the current one, or starts a run with it. */
    public static void pick(Object p, Challenge c) {
        if (state == State.SPINNING || state == State.ACTIVE || state == State.WAITING) {
            paused = false;
            deathBase = deathCounter.applyAsInt(p);
            spin(c);
        } else start(p, c);
    }

    private static void spin(Challenge forced) {
        Challenge pick = forced;
        if (pick == null) {
            List<Challenge> pool = new ArrayList<>();
            for (Challenge c : challenges) if (enabled.contains(c.category) && c.category != Challenge.Category.CLASSIC) pool.add(c);
            if (pool.isEmpty()) for (Challenge c : challenges) if (c.category != Challenge.Category.CLASSIC) pool.add(c);
            if (pool.size() > 1 && current != null) pool.remove(current);
            pick = pool.get(rng.nextInt(pool.size()));
        }
        List<Challenge> strip = new ArrayList<>();
        for (int i = 0; i < TARGET_INDEX + 5; i++) strip.add(challenges.get(rng.nextInt(challenges.size())));
        strip.set(TARGET_INDEX, pick);
        current = pick;
        spinStrip = strip;
        spinLeft = SPIN_TICKS;
        state = State.SPINNING;
        spinId++;
    }

    public static void tick(Object p) {
        if (!modEnabled || state == State.IDLE || state == State.ENDED || state == State.WAITING || paused) return;
        runTicks++;
        if (state == State.SPINNING) {
            if (--spinLeft <= 0) {
                baseline = current.condition.baseline(p);
                challengeTicks = 0;
                state = State.ACTIVE;
                if (current.onStart != null) current.onStart.accept(p);
            }
            return;
        }
        challengeTicks++;
        boolean died = deathCounter.applyAsInt(p) > deathBase;
        if (current.condition.test(p, baseline, challengeTicks)) {
            deathBase = deathCounter.applyAsInt(p);
            completed++;
            lastChallengeTicks = challengeTicks;
            Integer prev = bestTimes.get(current.id);
            lastWasBest = prev == null || challengeTicks < prev;
            if (lastWasBest) bestTimes.put(current.id, challengeTicks);
            history.add(0, String.format("#%d %s in %s%s", completed, current.name, formatTime(challengeTicks), lastWasBest ? " ★" : ""));
            save();
            completeId++;
            if (autoNext) spin(null);
            else state = State.WAITING;
        } else if (died && current.category != Challenge.Category.CLASSIC) {
            end("You died");
        }
    }

    public static void end(String reason) {
        if (state == State.IDLE || state == State.ENDED) return;
        endReason = reason;
        state = State.ENDED;
        paused = false;
        newBest = completed > bestCompleted || (completed == bestCompleted && completed > 0 && runTicks < bestTicks);
        if (newBest) { bestCompleted = completed; bestTicks = runTicks; save(); }
        endId++;
    }

    public static void togglePause() { if (state == State.SPINNING || state == State.ACTIVE) paused = !paused; }

    public static void setModEnabled(boolean on) {
        if (!on) { end("Mod turned off"); state = State.IDLE; }
        modEnabled = on;
        save();
    }

    public static String formatTime(int ticks) {
        int ms = ticks * 50;
        return String.format("%02d:%02d.%d", ms / 60000, (ms / 1000) % 60, (ms / 100) % 10);
    }

    public static String bestFor(Challenge c) {
        Integer b = bestTimes.get(c.id);
        return b == null ? null : formatTime(b);
    }

    private static Path file() { return Paths.get("config", "speedrun_roulette.properties"); }

    public static void load() {
        try (InputStream in = Files.newInputStream(file())) {
            Properties pr = new Properties(); pr.load(in);
            bestCompleted = Integer.parseInt(pr.getProperty("bestCompleted", "0"));
            bestTicks = Integer.parseInt(pr.getProperty("bestTicks", "0"));
            for (Challenge.Category c : Challenge.Category.values())
                if ("false".equals(pr.getProperty("category." + c.name()))) enabled.remove(c);
            hudMode = Integer.parseInt(pr.getProperty("hudMode", "0"));
            modEnabled = !"false".equals(pr.getProperty("modEnabled"));
            autoNext = "true".equals(pr.getProperty("autoNext"));
            for (String k : pr.stringPropertyNames())
                if (k.startsWith("best.")) bestTimes.put(k.substring(5), Integer.parseInt(pr.getProperty(k)));
        } catch (Exception ignored) { }
    }

    public static void save() {
        try {
            Files.createDirectories(file().getParent());
            Properties pr = new Properties();
            pr.setProperty("bestCompleted", "" + bestCompleted);
            pr.setProperty("bestTicks", "" + bestTicks);
            for (Challenge.Category c : Challenge.Category.values()) pr.setProperty("category." + c.name(), "" + enabled.contains(c));
            pr.setProperty("hudMode", "" + hudMode);
            pr.setProperty("modEnabled", "" + modEnabled);
            pr.setProperty("autoNext", "" + autoNext);
            for (Map.Entry<String, Integer> e : bestTimes.entrySet()) pr.setProperty("best." + e.getKey(), "" + e.getValue());
            try (OutputStream out = Files.newOutputStream(file())) { pr.store(out, "Speedrun Roulette"); }
        } catch (IOException ignored) { }
    }

    private RunManager() {}
}
