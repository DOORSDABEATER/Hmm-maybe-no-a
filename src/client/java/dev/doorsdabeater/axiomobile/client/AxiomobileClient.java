package dev.doorsdabeater.axiomobile.client;

import dev.doorsdabeater.axiomobile.Axiomobile;
import dev.doorsdabeater.axiomobile.client.ui.EditorScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;

public final class AxiomobileClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) ->
            dispatcher.register(ClientCommands.literal("axiomobile")
                .executes(context -> openEditor())
                .then(ClientCommands.literal("editor")
                    .executes(context -> openEditor())
                )
            )
        );
        Axiomobile.LOGGER.info("Axiomobile initialized. Type /axiomobile to open the editor.");
    }

    private static int openEditor() {
        Minecraft.getInstance().gui.setScreen(new EditorScreen());
        return 1;
    }
}
