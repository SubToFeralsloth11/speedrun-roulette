package dev.roulette;

import java.util.ArrayList;
import java.util.List;

/** Shared drawing + hit testing for the challenge picker list inside the Roulette menu. */
public final class MenuView {
    static final int ROW = 20, HEADER = 34;
    private static int lx, ly, lw, lh;
    private static double lscroll;

    public static double maxScroll(int h) {
        int content = RunManager.challenges.size() * ROW + 30 + RunManager.history.size() * 10;
        return Math.max(0, content - (h - HEADER));
    }

    public static void render(Canvas c, int x, int y, int w, int h, int mx, int my, double scroll) {
        lx = x; ly = y; lw = w; lh = h; lscroll = scroll;
        Fx.panel(c, x, y, w, h, 0xFFFFD34D, 0.5f);
        String st = RunManager.state == RunManager.State.IDLE ? "§7No run" :
                RunManager.state == RunManager.State.ENDED ? "§cRun over" : RunManager.paused ? "§cPaused" : "§aRunning";
        c.text(st + "  §f✔ " + RunManager.completed + "  ⌚ " + RunManager.formatTime(RunManager.runTicks)
                + "  §7Best §b" + RunManager.bestCompleted + " §7in §b" + RunManager.formatTime(RunManager.bestTicks), x + 8, y + 6, 0xFFFFFFFF);
        c.text("§6Click a challenge to play it now", x + 8, y + 19, 0xFFFFFFFF);
        c.fill(x + 6, y + HEADER - 3, x + w - 6, y + HEADER - 2, 0x40FFFFFF);

        int top = y + HEADER, bottom = y + h - 4;
        int yy = top - (int) scroll;
        Challenge cur = RunManager.current;
        for (Challenge ch : RunManager.challenges) {
            if (yy + ROW > top && yy < bottom && yy >= top - 2 && yy + ROW - 2 <= bottom + 2) {
                boolean hover = mx >= x + 6 && mx < x + w - 6 && my >= yy && my < yy + ROW - 2 && my >= top && my < bottom;
                boolean on = RunManager.enabled.contains(ch.category);
                int col = ch.category.color;
                int bg = hover ? Fx.withAlpha(col, 0.35f) : (ch == cur && RunManager.state != RunManager.State.IDLE ? 0x40FFFFFF : 0x30000000);
                if (hover) for (int i = 2; i >= 1; i--) c.fill(x + 6 - i, yy - i, x + w - 6 + i, yy + ROW - 2 + i, Fx.withAlpha(col, 0.15f * (3 - i)));
                c.fill(x + 6, yy, x + w - 6, yy + ROW - 2, bg);
                c.gradient(x + 6, yy, x + 9, yy + ROW - 2, col, Fx.shade(col, 0.4f));
                c.text((on ? "§f" : "§8") + ch.name, x + 14, yy + 5, 0xFFFFFFFF);
                String right = hover ? "§e▶ PLAY" : Fx.stars(ch.difficulty);
                String best = RunManager.bestFor(ch);
                String cat = (best != null ? "§b⏱ " + best + "  " : "") + (on ? "" : "§8") + ch.category.label;
                c.text(right, x + w - 12 - c.width(right), yy + 5, 0xFFFFFFFF);
                int cw = c.width(cat);
                c.text(cat, x + w - 22 - c.width(right) - cw, yy + 5, on ? Fx.lighten(col) : 0xFF555555);
            }
            yy += ROW;
        }
        yy += 8;
        if (yy > top && yy < bottom) c.text("§6History", x + 8, yy, 0xFFFFFFFF);
        yy += 12;
        List<String> hist;
        synchronized (RunManager.history) { hist = new ArrayList<>(RunManager.history); }
        if (hist.isEmpty() && yy > top && yy < bottom) c.text("§8Nothing yet", x + 8, yy, 0xFFFFFFFF);
        for (String hl : hist) {
            if (yy > top && yy < bottom) c.text("§7" + hl, x + 8, yy, 0xFFFFFFFF);
            yy += 10;
        }
    }

    /** Challenge under the mouse in the last rendered list, or null. */
    public static Challenge hit(double mx, double my) {
        int top = ly + HEADER, bottom = ly + lh - 4;
        if (mx < lx + 6 || mx >= lx + lw - 6 || my < top || my >= bottom) return null;
        int idx = (int) Math.floor((my - top + lscroll) / ROW);
        if (idx < 0 || idx >= RunManager.challenges.size()) return null;
        double inRow = (my - top + lscroll) - idx * ROW;
        return inRow < ROW - 2 ? RunManager.challenges.get(idx) : null;
    }

    private MenuView() {}
}
