package dev.roulette;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.options.KeyBinding;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.LiteralText;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class RouletteClient {
    public static int hudMode; // 0 top-left, 1 top-right, 2 hidden
    static KeyBinding startKey, pauseKey, listKey, hudKey;
    static final long SPIN_NANOS = 3_500_000_000L;
    static int seenSpin, seenComplete, lastTickSegment = -1;
    static long spinStart;
    static long flashUntil;
    static String flashText = "";
    static RunManager.State lastState = RunManager.State.IDLE;

    static void init() {
        RunManager.loadBest();
        startKey = reg("start", GLFW.GLFW_KEY_F6);
        pauseKey = reg("pause", GLFW.GLFW_KEY_F7);
        listKey = reg("list", GLFW.GLFW_KEY_F8);
        hudKey = reg("hud", GLFW.GLFW_KEY_F9);
        ClientTickEvents.END_CLIENT_TICK.register(RouletteClient::clientTick);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!(server instanceof IntegratedServer)) return;
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(mc.player.getUuid());
            if (p != null) RunManager.tick(p);
        });
        HudRenderCallback.EVENT.register((m, d) -> render(m));
    }

    static KeyBinding reg(String name, int key) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.speedrun_roulette." + name, InputUtil.Type.KEYSYM, key, "key.categories.speedrun_roulette"));
    }

    /** Runs an action on the integrated server thread with the server-side player. */
    static void onServer(java.util.function.Consumer<ServerPlayerEntity> action) {
        MinecraftClient mc = MinecraftClient.getInstance();
        IntegratedServer s = mc.getServer();
        if (s == null || mc.player == null) {
            if (mc.player != null) mc.player.sendMessage(new LiteralText("§cSpeedrun Roulette works in singleplayer worlds only."), false);
            return;
        }
        java.util.UUID id = mc.player.getUuid();
        s.execute(() -> { ServerPlayerEntity p = s.getPlayerManager().getPlayer(id); if (p != null) action.accept(p); });
    }

    public static void startRun() { onServer(RunManager::start); }
    public static void togglePause() { onServer(p -> RunManager.togglePause()); }

    static void clientTick(MinecraftClient mc) {
        while (startKey.wasPressed()) startRun();
        while (pauseKey.wasPressed()) togglePause();
        while (listKey.wasPressed()) mc.openScreen(new ChallengeScreen());
        while (hudKey.wasPressed()) { hudMode = (hudMode + 1) % 3; RunManager.saveBest(); }
        if (mc.player == null) return;
        if (RunManager.spinId != seenSpin) {
            seenSpin = RunManager.spinId; spinStart = System.nanoTime(); lastTickSegment = -1;
        }
        if (RunManager.completeId != seenComplete) {
            seenComplete = RunManager.completeId;
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F));
            flashText = "CHALLENGE COMPLETE!"; flashUntil = System.nanoTime() + 2_500_000_000L;
        }
        RunManager.State st = RunManager.state;
        if (st == RunManager.State.ENDED && lastState != RunManager.State.ENDED) {
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ENTITY_WITHER_DEATH, 1.0F));
        }
        lastState = st;
        if (spinning()) {
            int seg = (int) Math.floor(spinPos());
            if (seg != lastTickSegment) {
                lastTickSegment = seg;
                mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.6F));
            }
        }
    }

    static boolean spinning() { return seenSpin > 0 && System.nanoTime() - spinStart < SPIN_NANOS + 1_000_000_000L && RunManager.state != RunManager.State.ENDED; }

    /** Strip position in segments; eases out cubically onto TARGET_INDEX. */
    static double spinPos() {
        double t = Math.min(1.0, (System.nanoTime() - spinStart) / (double) SPIN_NANOS);
        double e = 1 - Math.pow(1 - t, 3);
        return e * RunManager.TARGET_INDEX;
    }

    static void render(MatrixStack m) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || mc.player == null) return;
        TextRenderer tr = mc.textRenderer;
        int sw = mc.getWindow().getScaledWidth();
        RunManager.State st = RunManager.state;
        if (st != RunManager.State.IDLE && spinning()) drawSpinner(m, tr, sw);

        if (System.nanoTime() < flashUntil) {
            float a = (flashUntil - System.nanoTime()) / 2.5e9f;
            int col = ((int) (a * 255) << 24) | 0x55FF55;
            m.push(); m.translate(sw / 2.0, 92, 0); m.scale(2, 2, 1);
            tr.drawWithShadow(m, flashText, -tr.getWidth(flashText) / 2f, 0, col);
            m.pop();
        }

        if (hudMode == 2) return;
        int w = 180, x = hudMode == 0 ? 4 : sw - w - 4, y = 4;
        Challenge c = RunManager.current;
        if (st == RunManager.State.IDLE) {
            panel(m, x, y, w, 24, 0xFF888888);
            tr.drawWithShadow(m, "§6Speedrun Roulette", x + 4, y + 3, 0xFFFFFF);
            tr.drawWithShadow(m, "§7F6 start  F8 menu", x + 4, y + 13, 0xFFFFFF);
            return;
        }
        if (st == RunManager.State.ENDED) {
            panel(m, x, y, w, 54, 0xFFAA0000);
            tr.drawWithShadow(m, "§c§lRUN OVER §r§7- " + RunManager.endReason, x + 4, y + 3, 0xFFFFFF);
            tr.drawWithShadow(m, "Completed: §a" + RunManager.completed, x + 4, y + 14, 0xFFFFFF);
            tr.drawWithShadow(m, "Time: §e" + RunManager.formatTime(RunManager.runTicks), x + 4, y + 24, 0xFFFFFF);
            tr.drawWithShadow(m, "Best: §b" + RunManager.bestCompleted + " §7in " + RunManager.formatTime(RunManager.bestTicks), x + 4, y + 34, 0xFFFFFF);
            tr.drawWithShadow(m, "§7F6 new run", x + 4, y + 44, 0xFFFFFF);
            return;
        }
        boolean showChallenge = st == RunManager.State.ACTIVE || !spinning();
        List<String> desc = showChallenge && c != null ? wrap(tr, c.description, w - 8) : java.util.Collections.emptyList();
        int h = 36 + desc.size() * 10;
        panel(m, x, y, w, h, c != null && showChallenge ? c.category.color : 0xFFFFAA00);
        if (showChallenge && c != null) {
            tr.drawWithShadow(m, c.name, x + 4, y + 3, c.category.color);
            int yy = y + 13;
            for (String l : desc) { tr.drawWithShadow(m, l, x + 4, yy, 0xCCCCCC); yy += 10; }
            tr.drawWithShadow(m, "§7" + c.category.label + "  " + stars(c.difficulty), x + 4, yy, 0xFFFFFF);
        } else {
            tr.drawWithShadow(m, "§eSpinning...", x + 4, y + 3, 0xFFFFFF);
        }
        String line = "§a✔ " + RunManager.completed + "   §f⌚ " + RunManager.formatTime(RunManager.runTicks) + (RunManager.paused ? "  §c§lPAUSED" : "");
        tr.drawWithShadow(m, line, x + 4, y + h - 11, 0xFFFFFF);
    }

    static String stars(int d) { return d == 1 ? "§a★☆☆" : d == 2 ? "§e★★☆" : "§c★★★"; }

    static List<String> wrap(TextRenderer tr, String s, int w) {
        List<String> out = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            if (line.length() > 0 && tr.getWidth(line + " " + word) > w) { out.add(line.toString()); line.setLength(0); }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    static void panel(MatrixStack m, int x, int y, int w, int h, int accent) {
        DrawableHelper.fill(m, x, y, x + w, y + h, 0xB0000000);
        DrawableHelper.fill(m, x, y, x + 2, y + h, accent);
    }

    static void drawSpinner(MatrixStack m, TextRenderer tr, int sw) {
        List<Challenge> strip = RunManager.spinStrip;
        if (strip.isEmpty()) return;
        int segW = 110, pw = Math.min(sw - 20, 3 * segW + 60), ph = 34;
        int left = sw / 2 - pw / 2, right = left + pw, top = 46;
        DrawableHelper.fill(m, left - 3, top - 3, right + 3, top + ph + 3, 0xFF2B2B2B);
        DrawableHelper.fill(m, left, top, right, top + ph, 0xFF000000);
        double pos = spinPos();
        int cx = sw / 2;
        for (int i = 0; i < strip.size(); i++) {
            int sx = (int) Math.round(cx + (i - pos) * segW - segW / 2.0);
            int ex = sx + segW;
            if (ex < left || sx > right) continue;
            Challenge c = strip.get(i);
            int col = c.category.color;
            int dark = (0xFF << 24) | (((col >> 16) & 0xFF) / 3 << 16) | (((col >> 8) & 0xFF) / 3 << 8) | ((col & 0xFF) / 3);
            DrawableHelper.fill(m, Math.max(sx + 1, left), top + 1, Math.min(ex - 1, right), top + ph - 1, dark);
            DrawableHelper.fill(m, Math.max(sx + 1, left), top + ph - 4, Math.min(ex - 1, right), top + ph - 1, col);
            String name = tr.trimToWidth(c.name, segW - 8);
            int tx = sx + segW / 2 - tr.getWidth(name) / 2;
            if (tx >= left && tx + tr.getWidth(name) <= right) tr.drawWithShadow(m, name, tx, top + 9, 0xFFFFFF);
            String cat = c.category.label;
            int cx2 = sx + segW / 2 - tr.getWidth(cat) / 2;
            if (cx2 >= left && cx2 + tr.getWidth(cat) <= right) tr.drawWithShadow(m, cat, cx2, top + 19, 0xAAAAAA);
        }
        // pointer
        DrawableHelper.fill(m, cx - 1, top - 6, cx + 1, top + ph + 6, 0xFFFFFF55);
        DrawableHelper.fill(m, cx - segW / 2, top - 3, cx + segW / 2, top - 1, 0xFFFFFF55);
        DrawableHelper.fill(m, cx - segW / 2, top + ph + 1, cx + segW / 2, top + ph + 3, 0xFFFFFF55);
        if (System.nanoTime() - spinStart >= SPIN_NANOS && RunManager.current != null) {
            String s = "» " + RunManager.current.name + " «";
            tr.drawWithShadow(m, s, cx - tr.getWidth(s) / 2f, top + ph + 8, RunManager.current.category.color);
        }
    }

    private RouletteClient() {}
}
