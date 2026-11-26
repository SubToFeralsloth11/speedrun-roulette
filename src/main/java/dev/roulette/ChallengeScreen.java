package dev.roulette;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;

import java.util.ArrayList;
import java.util.List;

public class ChallengeScreen extends Screen {
    private double scroll;

    public ChallengeScreen() { super(new LiteralText("Speedrun Roulette")); }

    @Override protected void init() {
        int bx = 10, by = 40;
        addButton(new ButtonWidget(bx, by, 120, 20, new LiteralText("Start / Restart Run"), b -> { RouletteClient.startRun(); onClose(); }));
        addButton(new ButtonWidget(bx, by + 22, 120, 20, new LiteralText("Pause / Resume"), b -> RouletteClient.togglePause()));
        addButton(new ButtonWidget(bx, by + 44, 120, 20, new LiteralText("Abandon Run"), b -> RouletteClient.onServer(p -> RunManager.end("Abandoned"))));
        addButton(new ButtonWidget(bx, by + 66, 120, 20, new LiteralText(hudLabel()), b -> {
            RouletteClient.hudMode = (RouletteClient.hudMode + 1) % 3; RunManager.saveBest(); b.setMessage(new LiteralText(hudLabel()));
        }));
        int y = by + 100;
        for (Challenge.Category c : Challenge.Category.values()) {
            addButton(new ButtonWidget(bx, y, 120, 16, new LiteralText(catLabel(c)), b -> {
                if (RunManager.enabled.contains(c)) RunManager.enabled.remove(c); else RunManager.enabled.add(c);
                RunManager.saveBest(); b.setMessage(new LiteralText(catLabel(c)));
            }));
            y += 17;
        }
    }

    static String hudLabel() { return "HUD: " + new String[]{"Top-left", "Top-right", "Hidden"}[RouletteClient.hudMode]; }
    static String catLabel(Challenge.Category c) { return (RunManager.enabled.contains(c) ? "§a✔ " : "§c✘ ") + c.label; }

    @Override public boolean mouseScrolled(double x, double y, double amount) { scroll = Math.max(0, scroll - amount * 20); return true; }

    @Override public void render(MatrixStack m, int mx, int my, float d) {
        renderBackground(m);
        textRenderer.drawWithShadow(m, "§6§lSpeedrun Roulette", 10, 8, 0xFFFFFF);
        textRenderer.drawWithShadow(m, "§7F6 start/restart · F7 pause · F8 this menu · F9 HUD position", 10, 22, 0xFFFFFF);
        textRenderer.drawWithShadow(m, "§7Categories (click to toggle):", 10, 130, 0xFFFFFF);
        int col = 145;
        List<String> lines = new ArrayList<>();
        lines.add("§eState: §f" + RunManager.state + (RunManager.paused ? " (paused)" : "") + "   §eCompleted: §f" + RunManager.completed
                + "   §eTime: §f" + RunManager.formatTime(RunManager.runTicks));
        lines.add("§eBest: §f" + RunManager.bestCompleted + " in " + RunManager.formatTime(RunManager.bestTicks));
        lines.add("");
        lines.add("§6History:");
        synchronized (RunManager.history) { for (String h : RunManager.history) lines.add("§7" + h); }
        lines.add("");
        lines.add("§6All challenges (" + Challenges.ALL.size() + "):");
        for (Challenge c : Challenges.ALL) lines.add((RunManager.enabled.contains(c.category) ? "" : "§8") + c.name + " §7- " + c.category.label + " " + RouletteClient.stars(c.difficulty));
        int y = 40 - (int) scroll;
        for (String l : lines) {
            if (y > 36 && y < height - 10) textRenderer.drawWithShadow(m, l, col, y, 0xFFFFFF);
            y += 10;
        }
        super.render(m, mx, my, d);
    }

    @Override public boolean isPauseScreen() { return false; }
}
