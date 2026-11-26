package dev.roulette;

import net.fabricmc.api.ClientModInitializer;

public class RouletteMod implements ClientModInitializer {
    @Override public void onInitializeClient() { RouletteClient.init(); }
}
