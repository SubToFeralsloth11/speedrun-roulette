package dev.roulette;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** All HUD visuals: roulette spinner, challenge card, banners and confetti. Version-independent. */
public final class Fx {
    static final double SPIN_SEC = 4.0, HOLD_SEC = 1.6;
    static final int SEG_W = 100, SPIN_H = 46, SPIN_TOP = 30;

    private static int seenSpin, seenComplete, seenEnd, lastSeg = -1;
    private static long spinStart, activeAt, bannerAt, endAt, lastFrame;
    private static boolean landed;
    private static String bannerTitle = "", bannerSub = "";
    private static int bannerColor;
    private static Challenge shown;
    private static RunManager.State lastState = RunManager.State.IDLE;
    private static final List<Confetti> confetti = new ArrayList<>();
    private static final Random rng = new Random();

    static final int[] PALETTE = {0xFFFF4D4D, 0xFFFFD34D, 0xFF5CFF7A, 0xFF4FA8FF, 0xFFC062FF, 0xFFFF6EC7, 0xFF2EE6D6, 0xFFFFFFFF};

    static final class Confetti {
        float x, y, vx, vy, rot, vr, w, h, flip, vflip, life, maxLife;
        int color;
    }

    static double now() { return System.nanoTime() / 1e9; }

    // ---------------------------------------------------------------- state tracking

    private static void track(Canvas c, Canvas.Sfx sfx) {
        long t = System.nanoTime();
        if (RunManager.spinId != seenSpin) {
            seenSpin = RunManager.spinId; spinStart = t; lastSeg = -1; landed = false;
        }
        if (RunManager.completeId != seenComplete) {
            seenComplete = RunManager.completeId;
            sfx.play("complete", 1f);
            String sub = shown != null ? shown.name + " in " + RunManager.formatTime(RunManager.lastChallengeTicks) : "";
            banner(RunManager.lastWasBest ? "NEW BEST TIME!" : "CHALLENGE COMPLETE!", sub, RunManager.lastWasBest ? 0xFFFFD34D : 0xFF5CFF7A);
            burst(c.screenW() / 2f, c.screenH() * 0.34f, 90, 7f, -1);
            cannon(0, c.screenH() * 0.55f, 1, 70);
            cannon(c.screenW(), c.screenH() * 0.55f, -1, 70);
        }
        if (RunManager.endId != seenEnd) {
            seenEnd = RunManager.endId; endAt = t;
            if (!"Mod turned off".equals(RunManager.endReason)) {
                sfx.play("fail", 1f);
                banner(RunManager.newBest ? "NEW BEST RUN!" : "RUN OVER", RunManager.endReason + " · " + RunManager.completed + " completed", RunManager.newBest ? 0xFFFFD34D : 0xFFFF4D4D);
                if (RunManager.newBest) { cannon(0, c.screenH() * 0.6f, 1, 90); cannon(c.screenW(), c.screenH() * 0.6f, -1, 90); }
            }
        }
        RunManager.State st = RunManager.state;
        if (st == RunManager.State.ACTIVE && lastState != RunManager.State.ACTIVE) activeAt = t;
        if (st == RunManager.State.ACTIVE) shown = RunManager.current;
        lastState = st;

        if (spinVisible()) {
            double p = spinPos();
            int seg = (int) Math.floor(p + 0.5);
            if (seg != lastSeg && !landed) {
                lastSeg = seg;
                sfx.play("click", 1.1f + 0.9f * (float) spinProgress());
            }
            if (!landed && spinProgress() >= 1) {
                landed = true;
                sfx.play("land", 1f);
                Challenge cur = RunManager.current;
                burst(c.screenW() / 2f, SPIN_TOP + SPIN_H / 2f, 45, 4.5f, cur != null ? cur.category.color : 0);
            }
        }
    }

    private static void banner(String title, String sub, int color) {
        bannerTitle = title; bannerSub = sub; bannerColor = color; bannerAt = System.nanoTime();
    }

    static double spinProgress() { return Math.min(1.0, (System.nanoTime() - spinStart) / 1e9 / SPIN_SEC); }

    static boolean spinVisible() {
        if (seenSpin == 0 || RunManager.state == RunManager.State.ENDED || RunManager.state == RunManager.State.IDLE) return false;
        return (System.nanoTime() - spinStart) / 1e9 < SPIN_SEC + HOLD_SEC;
    }

    /** Strip position in segments; eases out (quintic) onto TARGET_INDEX. */
    static double spinPos() {
        double t = spinProgress();
        return (1 - Math.pow(1 - t, 5)) * RunManager.TARGET_INDEX;
    }

    // ---------------------------------------------------------------- confetti

    static void burst(float x, float y, int n, float speed, int color) {
        for (int i = 0; i < n; i++) {
            double a = rng.nextDouble() * Math.PI * 2;
            float s = speed * (0.4f + rng.nextFloat());
            add(x, y, (float) Math.cos(a) * s * 60, (float) Math.sin(a) * s * 60 - 120, color);
        }
    }

    static void cannon(float x, float y, int dir, int n) {
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(50 + rng.nextDouble() * 30);
            float s = 260 + rng.nextFloat() * 260;
            add(x, y, (float) Math.cos(a) * s * dir, (float) -Math.sin(a) * s, -1);
        }
    }

    private static void add(float x, float y, float vx, float vy, int color) {
        if (confetti.size() > 600) return;
        Confetti p = new Confetti();
        p.x = x; p.y = y; p.vx = vx; p.vy = vy;
        p.rot = rng.nextFloat() * 360; p.vr = (rng.nextFloat() - 0.5f) * 720;
        p.w = 2 + rng.nextFloat() * 3; p.h = 3 + rng.nextFloat() * 4;
        p.flip = rng.nextFloat() * 6; p.vflip = 4 + rng.nextFloat() * 8;
        p.maxLife = p.life = 2.2f + rng.nextFloat() * 1.8f;
        p.color = color == -1 || color == 0 || rng.nextInt(3) == 0 ? PALETTE[rng.nextInt(PALETTE.length)] : color;
        confetti.add(p);
    }

    private static void drawConfetti(Canvas c, float dt) {
        for (int i = confetti.size() - 1; i >= 0; i--) {
            Confetti p = confetti.get(i);
            p.life -= dt;
            if (p.life <= 0 || p.y > c.screenH() + 20) { confetti.remove(i); continue; }
            p.vy += 420 * dt;
            p.vx *= (float) Math.pow(0.35, dt);
            p.vy *= (float) Math.pow(0.6, dt);
            p.x += (p.vx + (float) Math.sin(p.flip) * 25) * dt;
            p.y += p.vy * dt;
            p.rot += p.vr * dt; p.flip += p.vflip * dt;
            float alpha = Math.min(1f, p.life / 0.6f);
            float w = Math.max(0.6f, p.w * Math.abs((float) Math.cos(p.flip)));
            c.push();
            c.translate(p.x, p.y);
            c.rotate(p.rot);
            c.scale(0.5f);
            int col = withAlpha(shade(p.color, Math.cos(p.flip) > 0 ? 1f : 0.7f), alpha);
            c.fill((int) (-w), (int) (-p.h), (int) Math.ceil(w), (int) p.h, col);
            c.pop();
        }
    }

    // ---------------------------------------------------------------- render entry

    public static void render(Canvas c, Canvas.Sfx sfx) {
        long t = System.nanoTime();
        float dt = lastFrame == 0 ? 0 : Math.min(0.05f, (t - lastFrame) / 1e9f);
        lastFrame = t;
        if (!RunManager.modEnabled) { confetti.clear(); return; }
        track(c, sfx);
        if (spinVisible()) drawSpinner(c);
        if (RunManager.hudMode != 2) drawCard(c);
        drawBanner(c);
        drawConfetti(c, dt);
    }

    // ---------------------------------------------------------------- spinner

    private static void drawSpinner(Canvas c) {
        List<Challenge> strip = RunManager.spinStrip;
        if (strip.isEmpty()) return;
        double age = (System.nanoTime() - spinStart) / 1e9;
        double prog = spinProgress();
        int sw = c.screenW();
        int pw = Math.min(sw - 40, 5 * SEG_W), cx = sw / 2;
        int left = cx - pw / 2, right = left + pw, top = SPIN_TOP, bottom = top + SPIN_H;

        // intro scale / outro fade
        float appear = (float) easeOutBack(Math.min(1, age / 0.35));
        float fade = age > SPIN_SEC + HOLD_SEC - 0.35 ? (float) Math.max(0, (SPIN_SEC + HOLD_SEC - age) / 0.35) : 1f;
        c.push();
        c.translate(cx, (top + bottom) / 2f);
        c.scale(0.6f + 0.4f * appear * (0.9f + 0.1f * fade));
        c.translate(-cx, -(top + bottom) / 2f);

        double pulse = 0.5 + 0.5 * Math.sin(now() * (landed ? 10 : 5));
        int gold = 0xFFFFD34D;
        // outer glow
        for (int i = 6; i >= 1; i--) {
            int a = (int) ((landed ? 34 : 18) * (0.6 + 0.4 * pulse) * (7 - i) / 6 * fade);
            c.fill(left - 4 - i * 2, top - 4 - i * 2, right + 4 + i * 2, bottom + 4 + i * 2, (a << 24) | (gold & 0xFFFFFF));
        }
        // frame
        c.gradient(left - 5, top - 5, right + 5, bottom + 5, withAlpha(0xFFFFE680, fade), withAlpha(0xFFB07A10, fade));
        c.fill(left - 2, top - 2, right + 2, bottom + 2, withAlpha(0xFF1A1206, fade));
        c.fill(left, top, right, bottom, withAlpha(0xFF050508, fade));

        // chase lights on frame
        int chase = (int) (now() * (landed ? 8 : 6 + 18 * (1 - prog)));
        int n = 0;
        for (int x = left + 4; x < right - 2; x += 12, n++) {
            boolean lit = landed ? (chase % 2 == n % 2) : ((n + chase) % 3 == 0);
            bulb(c, x, top - 4, lit, fade);
            bulb(c, right - (x - left), bottom + 3, lit, fade);
        }

        // segments
        double pos = spinPos();
        for (int i = 0; i < strip.size(); i++) {
            int sx = (int) Math.round(cx + (i - pos) * SEG_W - SEG_W / 2.0);
            int ex = sx + SEG_W;
            if (ex < left || sx > right) continue;
            Challenge ch = strip.get(i);
            int col = ch.category.color;
            int x1 = Math.max(sx + 1, left), x2 = Math.min(ex - 1, right);
            c.gradient(x1, top + 1, x2, bottom - 1, withAlpha(shade(col, 0.55f), fade), withAlpha(shade(col, 0.18f), fade));
            c.fill(x1, top + 1, x2, top + 2, withAlpha(0x60FFFFFF, fade));
            c.fill(x1, bottom - 4, x2, bottom - 1, withAlpha(col, fade));
            boolean winner = landed && i == RunManager.TARGET_INDEX;
            if (winner) {
                int ga = (int) (90 + 120 * pulse);
                c.fill(x1, top + 1, x2, bottom - 1, (ga / 3 << 24) | 0xFFFFFF);
            }
            drawWrappedName(c, ch.name, sx + SEG_W / 2, top + 7, SEG_W - 10, left, right, withAlpha(winner ? 0xFFFFFFFF : 0xFFEFEFEF, fade));
            String cat = ch.category.label.toUpperCase();
            float cw = c.width(cat) * 0.6f;
            float tx = sx + SEG_W / 2f - cw / 2;
            if (tx >= left && tx + cw <= right) {
                c.push(); c.translate(tx, bottom - 12); c.scale(0.6f);
                c.text(cat, 0, 0, withAlpha(lighten(col), fade));
                c.pop();
            }
        }
        // edge vignette
        for (int k = 0; k < 28; k++) {
            int a = (int) (0xE0 * Math.pow(1 - k / 28.0, 1.6) * fade);
            c.fill(left + k, top, left + k + 1, bottom, a << 24 | 0x050508);
            c.fill(right - k - 1, top, right - k, bottom, a << 24 | 0x050508);
        }
        // pointer
        int pc = landed ? withAlpha(0xFFFFFFFF, fade) : withAlpha(gold, fade);
        c.fill(cx - 1, top, cx + 1, bottom, withAlpha(0x80FFFFFF, fade));
        for (int r = 0; r < 7; r++) {
            c.fill(cx - (7 - r), top - 12 + r, cx + (7 - r), top - 11 + r, pc);
            c.fill(cx - (7 - r), bottom + 11 - r, cx + (7 - r), bottom + 12 - r, pc);
        }

        // title
        String title = "SPEEDRUN ROULETTE";
        c.push(); c.translate(cx - c.width(title) * 0.75f / 2, top - 24); c.scale(0.75f);
        rainbow(c, title, 0, 0, fade);
        c.pop();

        // result
        if (landed && RunManager.current != null) {
            double la = age - SPIN_SEC;
            float s = (float) (1.4 * easeOutBack(Math.min(1, la / 0.4)));
            String res = "★ " + RunManager.current.name + " ★";
            c.push(); c.translate(cx, bottom + 22); c.scale(Math.max(0.01f, s));
            glowText(c, res, -c.width(res) / 2f, -4, withAlpha(RunManager.current.category.color, fade), fade);
            c.pop();
        }
        c.pop();
    }

    private static void bulb(Canvas c, int x, int y, boolean lit, float fade) {
        if (lit) {
            c.fill(x - 2, y - 2, x + 3, y + 3, withAlpha(0x60FFF3B0, fade));
            c.fill(x - 1, y - 1, x + 2, y + 2, withAlpha(0xFFFFFFE0, fade));
        } else {
            c.fill(x - 1, y - 1, x + 2, y + 2, withAlpha(0xFF6B4A0A, fade));
        }
    }

    private static void drawWrappedName(Canvas c, String name, int centerX, int y, int maxW, int left, int right, int color) {
        List<String> lines = wrap(c, name, maxW);
        if (lines.size() > 2) lines = lines.subList(0, 2);
        int yy = lines.size() == 1 ? y + 5 : y;
        for (String l : lines) {
            int w = c.width(l);
            int x = centerX - w / 2;
            if (x >= left && x + w <= right) c.text(l, x, yy, color);
            yy += 10;
        }
    }

    // ---------------------------------------------------------------- HUD card

    private static void drawCard(Canvas c) {
        RunManager.State st = RunManager.state;
        int w = 196, sw = c.screenW();
        boolean rightSide = RunManager.hudMode == 1;
        int x = rightSide ? sw - w - 6 : 6, y = 6;
        if (spinVisible() && !rightSide && x + w > sw / 2 - Math.min(sw - 40, 5 * SEG_W) / 2 - 12) {
            // keep the top-left card clear of the spinner on narrow screens
            y = SPIN_TOP + SPIN_H + 40;
        }

        if (st == RunManager.State.IDLE) {
            panel(c, x, y, w, 30, 0xFFFFD34D, 0.4f);
            c.push(); c.translate(x + 8, y + 5); c.scale(0.75f); rainbow(c, "SPEEDRUN ROULETTE", 0, 0, 1); c.pop();
            c.text(key("F6") + " §7Start   " + key("F8") + " §7Menu", x + 8, y + 16, 0xFFFFFFFF);
            return;
        }
        if (st == RunManager.State.ENDED) {
            int accent = RunManager.newBest ? 0xFFFFD34D : 0xFFFF4D4D;
            panel(c, x, y, w, 66, accent, 1f);
            glowText(c, RunManager.newBest ? "NEW BEST RUN!" : "RUN OVER", x + 8, y + 6, accent, 1);
            c.text("§7" + RunManager.endReason, x + 8, y + 18, 0xFFFFFFFF);
            c.text("§fCompleted §a§l" + RunManager.completed + "   §fTime §e" + RunManager.formatTime(RunManager.runTicks), x + 8, y + 30, 0xFFFFFFFF);
            c.text("§fBest §b" + RunManager.bestCompleted + " §7in §b" + RunManager.formatTime(RunManager.bestTicks), x + 8, y + 41, 0xFFFFFFFF);
            c.text(key("F6") + " §7New run", x + 8, y + 53, 0xFFFFFFFF);
            return;
        }
        if (st == RunManager.State.WAITING) {
            Challenge d = shown;
            int accent = 0xFF5CFF7A;
            panel(c, x, y, w, 58, accent, 1f);
            glowText(c, "✔ CHALLENGE COMPLETE", x + 8, y + 6, accent, 1);
            if (d != null) c.text("§f" + trim(c, d.name, w - 16), x + 8, y + 18, 0xFFFFFFFF);
            String best = d != null ? RunManager.bestFor(d) : null;
            c.text("§7Time §e" + RunManager.formatTime(RunManager.lastChallengeTicks) + (best != null ? "  §7Best §b" + best : "")
                    + (RunManager.lastWasBest ? " §6★" : ""), x + 8, y + 30, 0xFFFFFFFF);
            float a = (float) (0.6 + 0.4 * Math.sin(now() * 5));
            c.text(key("F6") + " Next challenge", x + 8, y + 43, withAlpha(0xFFFFFFFF, a));
            return;
        }

        Challenge ch = RunManager.current;
        boolean showCh = st == RunManager.State.ACTIVE && ch != null;
        // slide in when a challenge becomes active
        double since = (System.nanoTime() - activeAt) / 1e9;
        float slide = showCh ? (float) easeOutBack(Math.min(1, since / 0.5)) : 1f;
        float off = (1 - slide) * (w + 10) * (rightSide ? 1 : -1);
        c.push(); c.translate(off, 0);

        List<String> desc = showCh ? wrap(c, ch.description, w - 16) : new ArrayList<>();
        int h = showCh ? 72 + desc.size() * 10 : 40;
        int accent = showCh ? ch.category.color : 0xFFFFD34D;
        panel(c, x, y, w, h, accent, showCh ? 0.6f : 1f);

        c.push(); c.translate(x + 8, y + 5); c.scale(0.6f);
        rainbow(c, "SPEEDRUN ROULETTE", 0, 0, 1);
        c.pop();
        String num = "§7#" + (RunManager.completed + 1);
        c.text(num, x + w - 8 - c.width(num), y + 4, 0xFFFFFFFF);

        if (showCh) {
            float pop = (float) easeOutBack(Math.min(1, since / 0.45));
            c.push(); c.translate(x + 8, y + 15); c.scale(1.15f * Math.max(0.01f, pop));
            String name = trim(c, ch.name, (int) ((w - 16) / 1.15f));
            glowText(c, name, 0, 0, accent, 1);
            c.pop();
            int yy = y + 29;
            for (String l : desc) { c.text(l, x + 8, yy, 0xFFC8C8D0); yy += 10; }
            yy += 2;
            String cat = ch.category.label.toUpperCase();
            int cw = c.width(cat);
            c.fill(x + 8, yy - 1, x + 14 + cw, yy + 10, withAlpha(accent, 0.28f));
            c.fill(x + 8, yy - 1, x + 9, yy + 10, accent);
            c.text(cat, x + 11, yy + 1, lighten(accent));
            c.text(stars(ch.difficulty), x + 20 + cw, yy + 1, 0xFFFFFFFF);
            yy += 13;
            String best = RunManager.bestFor(ch);
            c.text("§7⏱ §f" + RunManager.formatTime(RunManager.challengeTicks) + "   §7Best §b" + (best != null ? best : "--:--"), x + 8, yy, 0xFFFFFFFF);
            yy += 12;
            c.fill(x + 8, yy, x + w - 8, yy + 1, 0x30FFFFFF);
        } else {
            double dots = (now() * 3) % 4;
            c.text("§eSpinning" + "...".substring(0, (int) dots % 4), x + 8, y + 16, 0xFFFFFFFF);
        }
        String done = "§a✔ §l" + RunManager.completed;
        String time = "§f⌚ " + RunManager.formatTime(RunManager.runTicks);
        c.text(done, x + 8, y + h - 12, 0xFFFFFFFF);
        c.text(time, x + w - 8 - c.width(time), y + h - 12, 0xFFFFFFFF);
        if (RunManager.paused) {
            float a = (float) (0.55 + 0.45 * Math.sin(now() * 6));
            String p = "❚❚ PAUSED";
            int px = x + w / 2 - c.width(p) / 2;
            c.fill(px - 4, y + h - 14, px + c.width(p) + 4, y + h - 2, withAlpha(0xFFB02020, a));
            c.text(p, px, y + h - 12, 0xFFFFFFFF);
        }
        c.pop();
    }

    private static String key(String k) { return "§8[§e" + k + "§8]"; }

    static String stars(int d) { return d == 1 ? "§a★§8★★" : d == 2 ? "§e★★§8★" : "§c★★★"; }

    /** Dark glassy panel with a pulsing glow border in the accent colour. */
    static void panel(Canvas c, int x, int y, int w, int h, int accent, float glow) {
        double pulse = 0.5 + 0.5 * Math.sin(now() * 3);
        for (int i = 4; i >= 1; i--) {
            int a = (int) (glow * (14 + 14 * pulse) * (5 - i) / 4);
            c.fill(x - i, y - i, x + w + i, y + h + i, (a << 24) | (accent & 0xFFFFFF));
        }
        c.gradient(x, y, x + w, y + h, 0xE8181826, 0xE8080810);
        c.fill(x, y, x + w, y + 1, withAlpha(accent, 0.8f));
        c.fill(x, y + h - 1, x + w, y + h, withAlpha(accent, 0.35f));
        c.gradient(x, y, x + 2, y + h, accent, shade(accent, 0.3f));
    }

    // ---------------------------------------------------------------- banner

    private static void drawBanner(Canvas c) {
        double age = (System.nanoTime() - bannerAt) / 1e9;
        if (bannerAt == 0 || age > 3.2) return;
        float fade = age > 2.6 ? (float) ((3.2 - age) / 0.6) : 1f;
        float s = (float) (2.2 * easeOutBack(Math.min(1, age / 0.45)));
        int cx = c.screenW() / 2;
        int y = (int) (c.screenH() * 0.30);
        // light rays
        int rw = (int) (c.width(bannerTitle) * 2.2f / 2 + 30);
        c.gradient(cx - rw, y - 16, cx + rw, y + 34, withAlpha(bannerColor & 0x00FFFFFF | 0x50000000, fade), 0);
        c.push(); c.translate(cx, y); c.scale(Math.max(0.01f, s));
        glowText(c, bannerTitle, -c.width(bannerTitle) / 2f, -4, withAlpha(bannerColor, fade), fade);
        c.pop();
        if (!bannerSub.isEmpty()) {
            c.push(); c.translate(cx, y + 18); c.scale(1.1f);
            c.text(bannerSub, -c.width(bannerSub) / 2f, 0, withAlpha(0xFFFFFFFF, fade));
            c.pop();
        }
    }

    // ---------------------------------------------------------------- text helpers

    static void glowText(Canvas c, String s, float x, float y, int color, float fade) {
        double pulse = 0.5 + 0.5 * Math.sin(now() * 4);
        int glow = withAlpha(color, (float) (0.22 + 0.18 * pulse) * fade);
        c.text(s, x - 1, y, glow); c.text(s, x + 1, y, glow);
        c.text(s, x, y - 1, glow); c.text(s, x, y + 1, glow);
        c.text(s, x, y, color);
    }

    static void rainbow(Canvas c, String s, float x, float y, float fade) {
        float xx = x;
        double t = now();
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            float hue = (float) ((t * 0.35 + i * 0.045) % 1.0);
            c.text(ch, xx, y, withAlpha(hsv(hue, 0.55f, 1f), fade));
            xx += c.width(ch);
        }
    }

    static List<String> wrap(Canvas c, String s, int w) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            if (line.length() > 0 && c.width(line + " " + word) > w) { out.add(line.toString()); line.setLength(0); }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    static String trim(Canvas c, String s, int w) {
        if (c.width(s) <= w) return s;
        while (s.length() > 1 && c.width(s + "…") > w) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    // ---------------------------------------------------------------- colour + easing

    static int withAlpha(int argb, float a) {
        int base = (argb >>> 24);
        int na = (int) (base * Math.max(0, Math.min(1, a)));
        return (na << 24) | (argb & 0xFFFFFF);
    }

    static int shade(int argb, float f) {
        int r = (int) (((argb >> 16) & 0xFF) * f), g = (int) (((argb >> 8) & 0xFF) * f), b = (int) ((argb & 0xFF) * f);
        return (argb & 0xFF000000) | (Math.min(255, r) << 16) | (Math.min(255, g) << 8) | Math.min(255, b);
    }

    static int lighten(int argb) {
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        return 0xFF000000 | ((r + 255) / 2 << 16) | ((g + 255) / 2 << 8) | ((b + 255) / 2);
    }

    static int hsv(float h, float s, float v) {
        int i = (int) (h * 6);
        float f = h * 6 - i, p = v * (1 - s), q = v * (1 - f * s), t = v * (1 - (1 - f) * s);
        float r, g, b;
        switch (i % 6) {
            case 0: r = v; g = t; b = p; break;
            case 1: r = q; g = v; b = p; break;
            case 2: r = p; g = v; b = t; break;
            case 3: r = p; g = q; b = v; break;
            case 4: r = t; g = p; b = v; break;
            default: r = v; g = p; b = q;
        }
        return 0xFF000000 | ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    static double easeOutBack(double t) {
        double c1 = 1.70158, c3 = c1 + 1;
        return 1 + c3 * Math.pow(t - 1, 3) + c1 * Math.pow(t - 1, 2);
    }

    private Fx() {}
}
