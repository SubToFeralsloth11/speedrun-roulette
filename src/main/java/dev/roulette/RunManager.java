package dev.roulette;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Run state. Mutated only on the integrated server thread; read by the client HUD. */
public final class RunManager {
    public enum State { IDLE, SPINNING, ACTIVE, ENDED }
    public static final int SPIN_TICKS = 80; // 4s; client animation is 3.5s

    public static volatile State state = State.IDLE;
    public static volatile boolean paused;
    public static volatile Challenge current;
    public static volatile int completed, runTicks, spinId, completeId;
    public static volatile List<Challenge> spinStrip = Collections.emptyList();
    public static final int TARGET_INDEX = 28;
    public static final List<String> history = Collections.synchronizedList(new ArrayList<>());
    public static final EnumSet<Challenge.Category> enabled = EnumSet.allOf(Challenge.Category.class);
    public static volatile String endReason = "";
    public static volatile int bestCompleted, bestTicks;

    private static int spinLeft, challengeTicks;
    private static long baseline, deathBase;
    private static final Random rng = new Random();

    public static void start(ServerPlayerEntity p) {
        completed = 0; runTicks = 0; paused = false; history.clear(); endReason = "";
        current = null;
        deathBase = deaths(p);
        spin();
    }

    static int deaths(ServerPlayerEntity p) { return p.getStatHandler().getStat(Stats.CUSTOM.getOrCreateStat(Stats.DEATHS)); }

    private static void spin() {
        List<Challenge> pool = new ArrayList<>();
        for (Challenge c : Challenges.ALL) if (enabled.contains(c.category)) pool.add(c);
        if (pool.isEmpty()) pool.addAll(Challenges.ALL);
        if (pool.size() > 1 && current != null) pool.remove(current);
        Challenge pick = pool.get(rng.nextInt(pool.size()));
        List<Challenge> strip = new ArrayList<>();
        for (int i = 0; i < TARGET_INDEX + 4; i++) strip.add(Challenges.ALL.get(rng.nextInt(Challenges.ALL.size())));
        strip.set(TARGET_INDEX, pick);
        current = pick;
        spinStrip = strip;
        spinLeft = SPIN_TICKS;
        state = State.SPINNING;
        spinId++;
    }

    public static void tick(ServerPlayerEntity p) {
        if (state == State.IDLE || state == State.ENDED || paused) return;
        runTicks++;
        if (state == State.SPINNING) {
            if (--spinLeft <= 0) {
                baseline = current.condition.baseline(p);
                challengeTicks = 0;
                state = State.ACTIVE;
            }
            return;
        }
        challengeTicks++;
        boolean died = deaths(p) > deathBase;
        if (current.condition.test(p, baseline, challengeTicks)) {
            deathBase = deaths(p);
            completed++;
            completeId++;
            history.add(0, String.format("#%d %s (%s)", completed, current.name, formatTime(runTicks)));
            spin();
        } else if (died) {
            end("You died");
        }
    }

    public static void end(String reason) {
        if (state == State.IDLE || state == State.ENDED) return;
        endReason = reason;
        state = State.ENDED;
        paused = false;
        if (completed > bestCompleted || (completed == bestCompleted && completed > 0 && runTicks < bestTicks)) {
            bestCompleted = completed; bestTicks = runTicks; saveBest();
        }
    }

    public static void togglePause() { if (state == State.SPINNING || state == State.ACTIVE) paused = !paused; }

    public static String formatTime(int ticks) {
        int ms = ticks * 50;
        return String.format("%02d:%02d.%d", ms / 60000, (ms / 1000) % 60, (ms / 100) % 10);
    }

    private static Path file() { return Paths.get("config", "speedrun_roulette.properties"); }

    public static void loadBest() {
        try (InputStream in = Files.newInputStream(file())) {
            Properties pr = new Properties(); pr.load(in);
            bestCompleted = Integer.parseInt(pr.getProperty("bestCompleted", "0"));
            bestTicks = Integer.parseInt(pr.getProperty("bestTicks", "0"));
            for (Challenge.Category c : Challenge.Category.values())
                if ("false".equals(pr.getProperty("category." + c.name()))) enabled.remove(c);
            RouletteClient.hudMode = Integer.parseInt(pr.getProperty("hudMode", "0"));
        } catch (Exception ignored) { }
    }

    public static void saveBest() {
        try {
            Files.createDirectories(file().getParent());
            Properties pr = new Properties();
            pr.setProperty("bestCompleted", "" + bestCompleted);
            pr.setProperty("bestTicks", "" + bestTicks);
            for (Challenge.Category c : Challenge.Category.values()) pr.setProperty("category." + c.name(), "" + enabled.contains(c));
            pr.setProperty("hudMode", "" + RouletteClient.hudMode);
            try (OutputStream out = Files.newOutputStream(file())) { pr.store(out, "Speedrun Roulette"); }
        } catch (IOException ignored) { }
    }

    private RunManager() {}
}
