package dev.doorsdabeater.axiomobile.client;

import dev.doorsdabeater.axiomobile.Axiomobile;
import dev.doorsdabeater.axiomobile.client.ui.EditorScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;

public final class AxiomobileClient implements ClientModInitializer {
    private static boolean openEditorNextTick;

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

        // Wait until the command/chat interaction has fully completed before changing screens.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openEditorNextTick) {
                openEditorNextTick = false;
                client.gui.setScreen(new EditorScreen());
                Axiomobile.LOGGER.info("Axiomobile editor screen opened.");
            }
        });

        Axiomobile.LOGGER.info("Axiomobile initialized. Type /axiomobile to open the editor.");
    }

    private static int openEditor() {
        openEditorNextTick = true;
        return 1;
    }
}
