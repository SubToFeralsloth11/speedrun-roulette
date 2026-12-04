package dev.roulette;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

public class ChallengeScreen extends Screen {
    private double scroll;
    private final @Nullable Screen parent;

    public ChallengeScreen(@Nullable Screen parent) { super(Component.literal("Speedrun Roulette")); this.parent = parent; }

    static Component lit(String s) { return Component.literal(s); }

    @Override protected void init() {
        int bx = 10, by = 34, bw = 130;
        addRenderableWidget(Button.builder(lit("§aStart / Restart Run"), b -> { RouletteClient.startRun(); onClose(); }).bounds(bx, by, bw, 20).build());
        addRenderableWidget(Button.builder(lit("Pause / Resume"), b -> RouletteClient.togglePause()).bounds(bx, by + 22, bw, 20).build());
        addRenderableWidget(Button.builder(lit("§cAbandon Run"), b -> RouletteClient.abandon()).bounds(bx, by + 44, bw, 20).build());
        addRenderableWidget(Button.builder(lit(hudLabel()), b -> {
            RunManager.hudMode = (RunManager.hudMode + 1) % 3; RunManager.save(); b.setMessage(lit(hudLabel()));
        }).bounds(bx, by + 66, bw, 20).build());
        addRenderableWidget(Button.builder(lit("§6Classic Run"), b -> { if (Challenges.CLASSIC != null) RouletteClient.pick(Challenges.CLASSIC); onClose(); }).bounds(bx, by + 132, 64, 16).build());
        addRenderableWidget(Button.builder(lit("Keybinds"), b -> minecraft.gui.setScreen(new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(this, minecraft.options))).bounds(bx + 66, by + 132, 64, 16).build());
        addRenderableWidget(Button.builder(RouletteClient.modLabel(RunManager.modEnabled), b -> {
            boolean on = !RunManager.modEnabled; RouletteClient.toggleMod(); b.setMessage(RouletteClient.modLabel(on));
        }).bounds(bx, by + 88, bw, 20).build());
        addRenderableWidget(Button.builder(lit(autoLabel()), b -> {
            RunManager.autoNext = !RunManager.autoNext; RunManager.save(); b.setMessage(lit(autoLabel()));
        }).bounds(bx, by + 110, bw, 20).build());
        addRenderableWidget(Button.builder(lit("§dPick Item / Mob..."), b -> minecraft.gui.setScreen(new CustomPickScreen(this)))
                .bounds(bx, by + 150, bw, 16).build());
        int y = by + 180;
        for (Challenge.Category c : Challenge.Category.values()) {
            if (y + 14 > height - 4) break;
            addRenderableWidget(Button.builder(lit(catLabel(c)), b -> {
                if (RunManager.enabled.contains(c)) RunManager.enabled.remove(c); else RunManager.enabled.add(c);
                RunManager.save(); b.setMessage(lit(catLabel(c)));
            }).bounds(bx, y, bw, 14).build());
            y += 15;
        }
    }

    static String hudLabel() { return "HUD: " + new String[]{"Top-left", "Top-right", "Hidden"}[RunManager.hudMode]; }
    static String catLabel(Challenge.Category c) { return (RunManager.enabled.contains(c) ? "§a✔ " : "§c✘ ") + c.label; }
    static String autoLabel() { return "Auto next: " + (RunManager.autoNext ? "§aON" : "§cOFF"); }

    static final int LIST_X = 152;

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        scroll = Math.max(0, Math.min(MenuView.maxScroll(height - 40), scroll - sy * 24));
        return true;
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (super.mouseClicked(e, dbl)) return true;
        Challenge c = MenuView.hit(e.x(), e.y());
        if (c != null && RunManager.modEnabled) { RouletteClient.pick(c); onClose(); return true; }
        return false;
    }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }

    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
        super.extractRenderState(g, mx, my, a);
        RouletteClient.GfxCanvas c = new RouletteClient.GfxCanvas(g);
        c.push(); c.translate(10, 8); c.scale(1.4f);
        Fx.rainbow(c, "SPEEDRUN ROULETTE", 0, 0, 1);
        c.pop();
        c.text("§8[§e" + RouletteClient.startKey.getTranslatedKeyMessage().getString() + "§8] §7start  §8[§e" + RouletteClient.pauseKey.getTranslatedKeyMessage().getString() + "§8] §7pause  §8[§e" + RouletteClient.listKey.getTranslatedKeyMessage().getString() + "§8] §7menu  §8[§e" + RouletteClient.hudKey.getTranslatedKeyMessage().getString() + "§8] §7HUD", 150, 12, 0xFFFFFFFF);
        c.text("§6Categories", 10, 203, 0xFFFFFFFF);
        MenuView.render(c, LIST_X, 30, width - LIST_X - 10, height - 40, mx, my, scroll);
    }
}
