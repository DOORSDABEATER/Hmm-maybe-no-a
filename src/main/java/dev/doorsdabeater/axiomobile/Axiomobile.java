package dev.doorsdabeater.axiomobile;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Axiomobile implements ModInitializer {
    public static final String MOD_ID = "axiomobile";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Axiomobile core initialized.");
    }
}
