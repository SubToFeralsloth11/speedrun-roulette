package dev.roulette;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.UUID;
import java.util.function.Consumer;

public final class RouletteClient implements ClientModInitializer {
    static KeyMapping startKey, pauseKey, listKey, hudKey;
    static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("speedrun_roulette", "main"));

    @Override public void onInitializeClient() {
        Challenges.register();
        RunManager.load();
        startKey = reg("start", GLFW.GLFW_KEY_F6);
        pauseKey = reg("pause", GLFW.GLFW_KEY_F7);
        listKey = reg("list", GLFW.GLFW_KEY_F8);
        hudKey = reg("hud", GLFW.GLFW_KEY_F9);
        ClientTickEvents.END_CLIENT_TICK.register(RouletteClient::clientTick);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!(server instanceof IntegratedServer)) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            ServerPlayer p = server.getPlayerList().getPlayer(mc.player.getUUID());
            if (p != null) RunManager.tick(p);
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("speedrun_roulette", "hud"),
                (g, dt) -> { if (Minecraft.getInstance().player != null) Fx.render(new GfxCanvas(g), RouletteClient::sound); });
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (!(screen instanceof PauseScreen)) return;
            Screens.getWidgets(screen).add(Button.builder(Component.literal("§6Roulette Menu"),
                    b -> mc.gui.setScreen(new ChallengeScreen(screen))).bounds(6, h - 48, 110, 20).build());
            Screens.getWidgets(screen).add(Button.builder(modLabel(RunManager.modEnabled), b -> {
                boolean on = !RunManager.modEnabled;
                toggleMod();
                b.setMessage(modLabel(on));
            }).bounds(6, h - 26, 110, 20).build());
        });
    }

    static Component modLabel(boolean on) { return Component.literal("Roulette: " + (on ? "§aON" : "§cOFF")); }

    static KeyMapping reg(String name, int key) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.speedrun_roulette." + name, InputConstants.Type.KEYSYM, key, CATEGORY));
    }

    static void onServer(Consumer<ServerPlayer> action) {
        Minecraft mc = Minecraft.getInstance();
        IntegratedServer s = mc.getSingleplayerServer();
        if (s == null || mc.player == null) {
            if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§cSpeedrun Roulette works in singleplayer worlds only."));
            return;
        }
        UUID id = mc.player.getUUID();
        s.execute(() -> { ServerPlayer p = s.getPlayerList().getPlayer(id); if (p != null) action.accept(p); });
    }

    public static void startRun() { if (RunManager.modEnabled) onServer(p -> RunManager.start(p, null)); }
    public static void pick(Challenge c) { if (RunManager.modEnabled) onServer(p -> RunManager.pick(p, c)); }
    public static void togglePause() { onServer(p -> RunManager.togglePause()); }
    public static void abandon() { onServer(p -> RunManager.end("Abandoned")); }
    public static void toggleMod() {
        boolean on = !RunManager.modEnabled;
        IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
        if (s != null) s.execute(() -> RunManager.setModEnabled(on)); else RunManager.setModEnabled(on);
    }

    static void clientTick(Minecraft mc) {
        while (startKey.consumeClick()) startRun();
        while (pauseKey.consumeClick()) if (RunManager.modEnabled) togglePause();
        while (listKey.consumeClick()) mc.gui.setScreen(new ChallengeScreen(null));
        while (hudKey.consumeClick()) { RunManager.hudMode = (RunManager.hudMode + 1) % 3; RunManager.save(); }
    }

    static void sound(String name, float pitch) {
        var sm = Minecraft.getInstance().getSoundManager();
        switch (name) {
            case "click" -> sm.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT, pitch));
            case "land" -> sm.play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, pitch));
            case "complete" -> sm.play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, pitch));
            case "fail" -> sm.play(SimpleSoundInstance.forUI(SoundEvents.WITHER_DEATH, pitch, 0.4f));
            default -> sm.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
        }
    }

    /** Canvas over the 26.x GuiGraphicsExtractor. */
    static final class GfxCanvas implements Canvas {
        final GuiGraphicsExtractor g;
        GfxCanvas(GuiGraphicsExtractor g) { this.g = g; }
        public void fill(int x1, int y1, int x2, int y2, int argb) { if ((argb >>> 24) > 0) g.fill(x1, y1, x2, y2, argb); }
        public void gradient(int x1, int y1, int x2, int y2, int top, int bottom) { g.fillGradient(x1, y1, x2, y2, top, bottom); }
        public void text(String s, float x, float y, int argb) {
            if ((argb >>> 24) < 4) return;
            g.pose().pushMatrix(); g.pose().translate(x, y);
            g.text(Minecraft.getInstance().font, s, 0, 0, argb, true);
            g.pose().popMatrix();
        }
        public int width(String s) { return Minecraft.getInstance().font.width(s); }
        public void push() { g.pose().pushMatrix(); }
        public void pop() { g.pose().popMatrix(); }
        public void translate(float x, float y) { g.pose().translate(x, y); }
        public void scale(float s) { g.pose().scale(s, s); }
        public void rotate(float deg) { g.pose().rotate((float) Math.toRadians(deg)); }
        public int screenW() { return g.guiWidth(); }
        public int screenH() { return g.guiHeight(); }
    }
}
