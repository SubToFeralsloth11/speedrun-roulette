package dev.roulette;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.options.KeyBinding;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.util.math.Vector3f;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.LiteralText;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;

public final class RouletteClient {
    static KeyBinding startKey, pauseKey, listKey, hudKey;

    static void init() {
        Challenges.register();
        RunManager.load();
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
        HudRenderCallback.EVENT.register((m, d) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.options.hudHidden || mc.player == null) return;
            Fx.render(new MatrixCanvas(m), RouletteClient::sound);
        });
    }

    static KeyBinding reg(String name, int key) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.speedrun_roulette." + name, InputUtil.Type.KEYSYM, key, "key.categories.speedrun_roulette"));
    }

    /** Runs an action on the integrated server thread with the server-side player. */
    static void onServer(Consumer<ServerPlayerEntity> action) {
        MinecraftClient mc = MinecraftClient.getInstance();
        IntegratedServer s = mc.getServer();
        if (s == null || mc.player == null) {
            if (mc.player != null) mc.player.sendMessage(new LiteralText("§cSpeedrun Roulette works in singleplayer worlds only."), false);
            return;
        }
        java.util.UUID id = mc.player.getUuid();
        s.execute(() -> { ServerPlayerEntity p = s.getPlayerManager().getPlayer(id); if (p != null) action.accept(p); });
    }

    public static void startRun() { if (RunManager.modEnabled) onServer(p -> RunManager.start(p, null)); }
    public static void pick(Challenge c) { if (RunManager.modEnabled) onServer(p -> RunManager.pick(p, c)); }
    public static void togglePause() { onServer(p -> RunManager.togglePause()); }
    public static void abandon() { onServer(p -> RunManager.end("Abandoned")); }
    public static void toggleMod() { boolean on = !RunManager.modEnabled; onServerOrLocal(() -> RunManager.setModEnabled(on)); }

    static void onServerOrLocal(Runnable r) {
        IntegratedServer s = MinecraftClient.getInstance().getServer();
        if (s != null) s.execute(r); else r.run();
    }

    static void clientTick(MinecraftClient mc) {
        while (startKey.wasPressed()) startRun();
        while (pauseKey.wasPressed()) if (RunManager.modEnabled) togglePause();
        while (listKey.wasPressed()) mc.openScreen(new ChallengeScreen());
        while (hudKey.wasPressed()) { RunManager.hudMode = (RunManager.hudMode + 1) % 3; RunManager.save(); }
    }

    static void sound(String name, float pitch) {
        SoundEvent e;
        switch (name) {
            case "click": e = SoundEvents.BLOCK_NOTE_BLOCK_HAT; break;
            case "land": e = SoundEvents.ENTITY_PLAYER_LEVELUP; break;
            case "complete": e = SoundEvents.UI_TOAST_CHALLENGE_COMPLETE; break;
            case "fail": e = SoundEvents.ENTITY_WITHER_DEATH; break;
            default: e = SoundEvents.UI_BUTTON_CLICK;
        }
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(e, pitch));
    }

    /** Canvas over a 1.16 MatrixStack. */
    static final class MatrixCanvas implements Canvas {
        static final Gradient G = new Gradient();
        final MatrixStack m;
        MatrixCanvas(MatrixStack m) { this.m = m; }

        static final class Gradient extends DrawableHelper {
            void draw(MatrixStack m, int x1, int y1, int x2, int y2, int a, int b) { fillGradient(m, x1, y1, x2, y2, a, b); }
        }

        public void fill(int x1, int y1, int x2, int y2, int argb) { if ((argb >>> 24) > 0) DrawableHelper.fill(m, x1, y1, x2, y2, argb); }
        public void gradient(int x1, int y1, int x2, int y2, int top, int bottom) { G.draw(m, x1, y1, x2, y2, top, bottom); }
        public void text(String s, float x, float y, int argb) {
            // 1.16 treats alpha < 4 as opaque; skip near-invisible text instead.
            if ((argb >>> 24) < 8) return;
            MinecraftClient.getInstance().textRenderer.drawWithShadow(m, s, x, y, argb);
        }
        public int width(String s) { return MinecraftClient.getInstance().textRenderer.getWidth(s); }
        public void push() { m.push(); }
        public void pop() { m.pop(); }
        public void translate(float x, float y) { m.translate(x, y, 0); }
        public void scale(float s) { m.scale(s, s, 1); }
        public void rotate(float deg) { m.multiply(Vector3f.POSITIVE_Z.getDegreesQuaternion(deg)); }
        public int screenW() { return MinecraftClient.getInstance().getWindow().getScaledWidth(); }
        public int screenH() { return MinecraftClient.getInstance().getWindow().getScaledHeight(); }
    }

    private RouletteClient() {}
}
