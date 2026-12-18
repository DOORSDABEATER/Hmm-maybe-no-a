package dev.doorsdabeater.axiomobile.editor;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.Permissions;

/** Registers server-side editor actions so single-player and modded servers edit authoritative worlds. */
public final class EditorCommands {
    private EditorCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("axm").requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(Commands.literal("pos1").executes(ctx -> mark(ctx.getSource().getPlayerOrException(), true)))
                .then(Commands.literal("pos2").executes(ctx -> mark(ctx.getSource().getPlayerOrException(), false)))
                .then(Commands.literal("copy").executes(ctx -> copy(ctx.getSource().getPlayerOrException(), false)))
                .then(Commands.literal("cut").executes(ctx -> copy(ctx.getSource().getPlayerOrException(), true)))
                .then(Commands.literal("paste").executes(ctx -> paste(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("undo").executes(ctx -> history(ctx.getSource().getPlayerOrException(), true)))
                .then(Commands.literal("redo").executes(ctx -> history(ctx.getSource().getPlayerOrException(), false)))
                .then(Commands.literal("rotate").executes(ctx -> rotate(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("move")
                    .then(Commands.argument("x", IntegerArgumentType.integer(-512, 512))
                        .then(Commands.argument("y", IntegerArgumentType.integer(-512, 512))
                            .then(Commands.argument("z", IntegerArgumentType.integer(-512, 512))
                                .executes(ctx -> move(ctx.getSource().getPlayerOrException(),
                                    IntegerArgumentType.getInteger(ctx, "x"),
                                    IntegerArgumentType.getInteger(ctx, "y"),
                                    IntegerArgumentType.getInteger(ctx, "z")))))))
                .then(Commands.literal("set")
                    .then(Commands.argument("block", StringArgumentType.word())
                        .executes(ctx -> fill(ctx.getSource().getPlayerOrException(),
                            resolveBlock(StringArgumentType.getString(ctx, "block"))))))
                .then(Commands.literal("replace")
                    .then(Commands.argument("from", StringArgumentType.word())
                        .then(Commands.argument("to", StringArgumentType.word())
                            .executes(ctx -> replace(ctx.getSource().getPlayerOrException(),
                                resolveBlock(StringArgumentType.getString(ctx, "from")),
                                resolveBlock(StringArgumentType.getString(ctx, "to")))))))
            )
        );
    }

    private static ServerLevel level(ServerPlayer player) {
        return (ServerLevel) player.level();
    }

    private static BlockState resolveBlock(String id) {
        Identifier key = Identifier.parse(id.contains(":") ? id : "minecraft:" + id);
        var holder = BuiltInRegistries.BLOCK.get(key)
            .orElseThrow(() -> new IllegalArgumentException("Unknown block: " + id));
        return holder.value().defaultBlockState();
    }

    private static int mark(ServerPlayer player, boolean first) {
        ServerEditorSessions.State state = ServerEditorSessions.get(player);
        if (first) state.markFirst(player.blockPosition()); else state.markSecond(player.blockPosition());
        player.sendSystemMessage(Component.literal((first ? "Selection corner A" : "Selection corner B")
            + " set to " + player.blockPosition().toShortString()));
        return 1;
    }

    private static int copy(ServerPlayer player, boolean cut) {
        ServerEditorSessions.State state = ServerEditorSessions.get(player);
        try {
            BlockRegion region = state.selection();
            ServerLevel level = level(player);
            state.setClipboard(cut
                ? EditorWorldOperations.cut(level, region, state.history())
                : EditorWorldOperations.copy(level, region));
            player.sendSystemMessage(Component.literal((cut ? "Cut " : "Copied ") + region.volume() + " blocks."));
            return 1;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int paste(ServerPlayer player) {
        ServerEditorSessions.State state = ServerEditorSessions.get(player);
        try {
            EditorWorldOperations.paste(level(player), state.clipboard(), player.blockPosition(), state.history());
            player.sendSystemMessage(Component.literal("Pasted clipboard at your position."));
            return 1;
        } catch (IllegalArgumentException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int fill(ServerPlayer player, net.minecraft.world.level.block.state.BlockState block) {
        ServerEditorSessions.State state = ServerEditorSessions.get(player);
        try {
            BlockRegion region = state.selection();
            EditorWorldOperations.fill(level(player), region, block, state.history());
            player.sendSystemMessage(Component.literal("Filled " + region.volume() + " blocks."));
            return 1;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int replace(ServerPlayer player, net.minecraft.world.level.block.state.BlockState from,
                               net.minecraft.world.level.block.state.BlockState to) {
        ServerEditorSessions.State state = ServerEditorSessions.get(player);
        try {
            int count = EditorWorldOperations.replace(level(player), state.selection(), from, to, state.history());
            player.sendSystemMessage(Component.literal("Replaced " + count + " blocks."));
            return 1;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int move(ServerPlayer player, int x, int y, int z) {
        ServerEditorSessions.State state = ServerEditorSessions.get(player);
        try {
            BlockRegion region = state.selection();
            EditorWorldOperations.move(level(player), region, x, y, z, state.history());
            state.markFirst(new BlockPos(region.minX() + x, region.minY() + y, region.minZ() + z));
            state.markSecond(new BlockPos(region.maxX() + x, region.maxY() + y, region.maxZ() + z));
            player.sendSystemMessage(Component.literal("Moved selection by " + x + ", " + y + ", " + z + "."));
            return 1;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int rotate(ServerPlayer player) {
        ServerEditorSessions.State state = ServerEditorSessions.get(player);
        try {
            BlockRegion rotated = EditorWorldOperations.rotateClockwise(level(player), state.selection(), state.history());
            state.markFirst(new BlockPos(rotated.minX(), rotated.minY(), rotated.minZ()));
            state.markSecond(new BlockPos(rotated.maxX(), rotated.maxY(), rotated.maxZ()));
            player.sendSystemMessage(Component.literal("Rotated selection 90 degrees clockwise."));
            return 1;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int history(ServerPlayer player, boolean undo) {
        EditorHistory history = ServerEditorSessions.get(player).history();
        boolean changed = undo ? history.undo() : history.redo();
        player.sendSystemMessage(Component.literal(changed ? (undo ? "Undo applied." : "Redo applied.")
            : (undo ? "Nothing to undo." : "Nothing to redo.")));
        return changed ? 1 : 0;
    }
}
