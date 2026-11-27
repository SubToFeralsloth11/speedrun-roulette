package dev.roulette;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;

public class ChallengeScreen extends Screen {
    private double scroll;
    private final Screen parent;

    public ChallengeScreen() { this(null); }
    public ChallengeScreen(Screen parent) { super(new LiteralText("Speedrun Roulette")); this.parent = parent; }

    @Override protected void init() {
        int bx = 10, by = 34, bw = 130;
        addButton(new ButtonWidget(bx, by, bw, 20, new LiteralText("§aStart / Restart Run"), b -> { RouletteClient.startRun(); onClose(); }));
        addButton(new ButtonWidget(bx, by + 22, bw, 20, new LiteralText("Pause / Resume"), b -> RouletteClient.togglePause()));
        addButton(new ButtonWidget(bx, by + 44, bw, 20, new LiteralText("§cAbandon Run"), b -> RouletteClient.abandon()));
        addButton(new ButtonWidget(bx, by + 66, bw, 20, new LiteralText(hudLabel()), b -> {
            RunManager.hudMode = (RunManager.hudMode + 1) % 3; RunManager.save(); b.setMessage(new LiteralText(hudLabel()));
        }));
        addButton(new ButtonWidget(bx, by + 132, 64, 16, new LiteralText("§6Classic Run"), b -> { if (Challenges.CLASSIC != null) RouletteClient.pick(Challenges.CLASSIC); onClose(); }));
        addButton(new ButtonWidget(bx + 66, by + 132, 64, 16, new LiteralText("Keybinds"), b -> client.openScreen(new net.minecraft.client.gui.screen.options.ControlsOptionsScreen(this, client.options))));
        addButton(new ButtonWidget(bx, by + 88, bw, 20, new LiteralText(modLabel()), b -> {
            RouletteClient.toggleMod(); b.setMessage(new LiteralText(modLabel(!RunManager.modEnabled)));
        }));
        addButton(new ButtonWidget(bx, by + 110, bw, 20, new LiteralText(autoLabel()), b -> {
            RunManager.autoNext = !RunManager.autoNext; RunManager.save(); b.setMessage(new LiteralText(autoLabel()));
        }));
        int y = by + 164;
        for (Challenge.Category c : Challenge.Category.values()) {
            if (y + 14 > height - 4) break;
            addButton(new ButtonWidget(bx, y, bw, 14, new LiteralText(catLabel(c)), b -> {
                if (RunManager.enabled.contains(c)) RunManager.enabled.remove(c); else RunManager.enabled.add(c);
                RunManager.save(); b.setMessage(new LiteralText(catLabel(c)));
            }));
            y += 15;
        }
    }

    static String hudLabel() { return "HUD: " + new String[]{"Top-left", "Top-right", "Hidden"}[RunManager.hudMode]; }
    static String modLabel() { return modLabel(RunManager.modEnabled); }
    static String modLabel(boolean on) { return "Roulette: " + (on ? "§aON" : "§cOFF"); }
    static String catLabel(Challenge.Category c) { return (RunManager.enabled.contains(c) ? "§a✔ " : "§c✘ ") + c.label; }
    static String autoLabel() { return "Auto next: " + (RunManager.autoNext ? "§aON" : "§cOFF"); }

    int listX() { return 152; }

    @Override public boolean mouseScrolled(double x, double y, double amount) {
        scroll = Math.max(0, Math.min(MenuView.maxScroll(height - 40), scroll - amount * 24));
        return true;
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        Challenge c = MenuView.hit(mx, my);
        if (c != null && RunManager.modEnabled) { RouletteClient.pick(c); onClose(); return true; }
        return false;
    }

    @Override public void onClose() { client.openScreen(parent); }

    @Override public void render(MatrixStack m, int mx, int my, float d) {
        renderBackground(m);
        RouletteClient.MatrixCanvas c = new RouletteClient.MatrixCanvas(m);
        m.push(); m.translate(10, 8, 0); m.scale(1.4f, 1.4f, 1);
        Fx.rainbow(c, "SPEEDRUN ROULETTE", 0, 0, 1);
        m.pop();
        textRenderer.drawWithShadow(m, "§8[§e" + RouletteClient.startKey.getBoundKeyLocalizedText().getString() + "§8] §7start  §8[§e" + RouletteClient.pauseKey.getBoundKeyLocalizedText().getString() + "§8] §7pause  §8[§e" + RouletteClient.listKey.getBoundKeyLocalizedText().getString() + "§8] §7menu  §8[§e" + RouletteClient.hudKey.getBoundKeyLocalizedText().getString() + "§8] §7HUD", 150, 12, 0xFFFFFF);
        textRenderer.drawWithShadow(m, "§6Categories", 10, 186, 0xFFFFFF);
        MenuView.render(c, listX(), 30, width - listX() - 10, height - 40, mx, my, scroll);
        super.render(m, mx, my, d);
    }

    @Override public boolean isPauseScreen() { return true; }
}
