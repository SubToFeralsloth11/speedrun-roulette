package dev.roulette.mixin;

import dev.roulette.ChallengeScreen;
import dev.roulette.RouletteClient;
import dev.roulette.RunManager;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the Roulette on/off toggle and menu button to the pause menu (bottom-left corner). */
@Mixin(GameMenuScreen.class)
public abstract class GameMenuScreenMixin extends Screen {
    protected GameMenuScreenMixin(Text title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void roulette$addButtons(CallbackInfo ci) {
        addButton(new ButtonWidget(6, height - 26, 110, 20, label(RunManager.modEnabled), b -> {
            boolean on = !RunManager.modEnabled;
            RouletteClient.toggleMod();
            b.setMessage(label(on));
        }));
        addButton(new ButtonWidget(6, height - 48, 110, 20, new LiteralText("§6Roulette Menu"),
                b -> client.openScreen(new ChallengeScreen(this))));
    }

    private static Text label(boolean on) { return new LiteralText("Roulette: " + (on ? "§aON" : "§cOFF")); }
}
