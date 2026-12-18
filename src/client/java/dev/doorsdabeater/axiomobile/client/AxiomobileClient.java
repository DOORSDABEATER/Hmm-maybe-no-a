package dev.doorsdabeater.axiomobile.client;

import dev.doorsdabeater.axiomobile.Axiomobile;
import dev.doorsdabeater.axiomobile.client.ui.EditorScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.doorsdabeater.axiomobile.io.SchematicData;
import dev.doorsdabeater.axiomobile.io.SchematicIO;
import dev.doorsdabeater.axiomobile.editor.EditorSession;
import java.io.File;
import java.io.IOException;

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
                .then(ClientCommands.literal("import")
                    .then(ClientCommands.argument("file", StringArgumentType.greedyString())
                        .executes(context -> importSchematic(StringArgumentType.getString(context, "file")))
                    )
                )
                .then(ClientCommands.literal("schematic")
                    .executes(context -> showSchematicInfo())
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

    private static int importSchematic(String path) {
        File file = new File(path);
        try {
            SchematicData schematic = SchematicIO.read(file);
            EditorSession.getInstance().setLoadedSchematic(schematic);
            Axiomobile.LOGGER.info("Imported {}: {}x{}x{} ({} non-air blocks)",
                file.getName(), schematic.width(), schematic.height(), schematic.length(), schematic.blocks().size());
            return 1;
        } catch (IOException | IllegalArgumentException exception) {
            Axiomobile.LOGGER.error("Could not import schematic '{}': {}", path, exception.getMessage());
            return 0;
        }
    }

    private static int showSchematicInfo() {
        SchematicData schematic = EditorSession.getInstance().loadedSchematic();
        if (schematic == null) {
            Axiomobile.LOGGER.info("No schematic loaded. Use /axiomobile import <absolute-file-path>.");
            return 0;
        }
        Axiomobile.LOGGER.info("Loaded {}: {}x{}x{}, {} non-air blocks",
            schematic.sourceFormat(), schematic.width(), schematic.height(), schematic.length(), schematic.blocks().size());
        return 1;
    }

    private static int openEditor() {
        openEditorNextTick = true;
        return 1;
    }
}
