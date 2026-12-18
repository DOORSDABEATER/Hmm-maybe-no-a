package dev.doorsdabeater.axiomobile.client;

import dev.doorsdabeater.axiomobile.Axiomobile;
import net.fabricmc.api.ClientModInitializer;

public final class AxiomobileClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Axiomobile.LOGGER.info("Axiomobile client initialized. Desktop and touch UI systems are ready to load.");
    }
}
