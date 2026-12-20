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
                .then(Commands.literal("pos1")
                    .executes(ctx -> mark(ctx.getSource().getPlayerOrException(), true))
                    .then(Commands.argument("x", IntegerArgumentType.integer())
                        .then(Commands.argument("y", IntegerArgumentType.integer())
                            .then(Commands.argument("z", IntegerArgumentType.integer())
                                .executes(ctx -> markAt(ctx.getSource().getPlayerOrException(), true,
                                    IntegerArgumentType.getInteger(ctx, "x"), IntegerArgumentType.getInteger(ctx, "y"),
                                    IntegerArgumentType.getInteger(ctx, "z")))))))
                .then(Commands.literal("pos2")
                    .executes(ctx -> mark(ctx.getSource().getPlayerOrException(), false))
                    .then(Commands.argument("x", IntegerArgumentType.integer())
                        .then(Commands.argument("y", IntegerArgumentType.integer())
                            .then(Commands.argument("z", IntegerArgumentType.integer())
                                .executes(ctx -> markAt(ctx.getSource().getPlayerOrException(), false,
                                    IntegerArgumentType.getInteger(ctx, "x"), IntegerArgumentType.getInteger(ctx, "y"),
                                    IntegerArgumentType.getInteger(ctx, "z")))))))
                .then(Commands.literal("copy").executes(ctx -> copy(ctx.getSource().getPlayerOrException(), false)))
                .then(Commands.literal("cut").executes(ctx -> copy(ctx.getSource().getPlayerOrException(), true)))
                .then(Commands.literal("paste").executes(ctx -> paste(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("undo").executes(ctx -> history(ctx.getSource().getPlayerOrException(), true)))
                .then(Commands.literal("redo").executes(ctx -> history(ctx.getSource().getPlayerOrException(), false)))
                .then(Commands.literal("rotate").executes(ctx -> rotate(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("duplicate")
                    .then(Commands.argument("x", IntegerArgumentType.integer(-512, 512))
                        .then(Commands.argument("y", IntegerArgumentType.integer(-512, 512))
                            .then(Commands.argument("z", IntegerArgumentType.integer(-512, 512))
                                .executes(ctx -> duplicate(ctx.getSource().getPlayerOrException(),
                                    IntegerArgumentType.getInteger(ctx, "x"), IntegerArgumentType.getInteger(ctx, "y"),
                                    IntegerArgumentType.getInteger(ctx, "z")))))))
                .then(Commands.literal("mirror")
                    .then(Commands.literal("x").executes(ctx -> mirror(ctx.getSource().getPlayerOrException(), true)))
                    .then(Commands.literal("z").executes(ctx -> mirror(ctx.getSource().getPlayerOrException(), false))))
                .then(Commands.literal("expand")
                    .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                        .executes(ctx -> expand(ctx.getSource().getPlayerOrException(),
                            IntegerArgumentType.getInteger(ctx, "amount")))))
                .then(Commands.literal("shrink")
                    .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                        .executes(ctx -> shrink(ctx.getSource().getPlayerOrException(),
                            IntegerArgumentType.getInteger(ctx, "amount")))))
                .then(Commands.literal("selection")
                    .then(Commands.literal("clear").executes(ctx -> clearSelection(ctx.getSource().getPlayerOrException())))
                    .then(Commands.literal("info").executes(ctx -> selectionInfo(ctx.getSource().getPlayerOrException()))))
                .then(Commands.literal("mask")
                    .then(Commands.literal("clear").executes(ctx -> clearMask(ctx.getSource().getPlayerOrException())))
                    .then(Commands.literal("point")
                        .then(Commands.argument("x", IntegerArgumentType.integer())
                            .then(Commands.argument("z", IntegerArgumentType.integer())
                                .executes(ctx -> addMaskPoint(ctx.getSource().getPlayerOrException(),
                                    IntegerArgumentType.getInteger(ctx, "x"),
                                    IntegerArgumentType.getInteger(ctx, "z"))))))
                    .then(Commands.literal("block")
                        .then(Commands.argument("x", IntegerArgumentType.integer())
                            .then(Commands.argument("y", IntegerArgumentType.integer())
                                .then(Commands.argument("z", IntegerArgumentType.integer())
                                    .executes(ctx -> addMaskBlock(ctx.getSource().getPlayerOrException(),
                                        IntegerArgumentType.getInteger(ctx, "x"),
                                        IntegerArgumentType.getInteger(ctx, "y"),
                                        IntegerArgumentType.getInteger(ctx, "z")))))))
                    .then(Commands.literal("blocks")
                        .then(Commands.argument("positions", StringArgumentType.greedyString())
                            .executes(ctx -> addMaskBlocks(ctx.getSource().getPlayerOrException(),
                                StringArgumentType.getString(ctx, "positions")))))
                    .then(Commands.literal("finish")
                        .then(Commands.argument("minY", IntegerArgumentType.integer())
                            .then(Commands.argument("maxY", IntegerArgumentType.integer())
                                .executes(ctx -> finishMask(ctx.getSource().getPlayerOrException(),
                                    IntegerArgumentType.getInteger(ctx, "minY"),
                                    IntegerArgumentType.getInteger(ctx, "maxY")))))))
                .then(Commands.literal("stack")
                    .then(Commands.argument("count", IntegerArgumentType.integer(1, 32))
                        .then(Commands.argument("x", IntegerArgumentType.integer(-512, 512))
                            .then(Commands.argument("y", IntegerArgumentType.integer(-512, 512))
                                .then(Commands.argument("z", IntegerArgumentType.integer(-512, 512))
                                    .executes(ctx -> stack(ctx.getSource().getPlayerOrException(),
                                        IntegerArgumentType.getInteger(ctx, "count"),
                                        IntegerArgumentType.getInteger(ctx, "x"),
                                        IntegerArgumentType.getInteger(ctx, "y"),
                                        IntegerArgumentType.getInteger(ctx, "z"))))))))
                .then(Commands.literal("smooth")
                    .executes(ctx -> smooth(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("terrain")
                    .then(Commands.literal("raise")
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1, 24))
                            .then(Commands.argument("block", StringArgumentType.word())
                                .executes(ctx -> terrain(ctx.getSource().getPlayerOrException(), 1,
                                    IntegerArgumentType.getInteger(ctx, "radius"),
                                    resolveBlock(StringArgumentType.getString(ctx, "block")))))))
                    .then(Commands.literal("lower")
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1, 24))
                            .executes(ctx -> terrain(ctx.getSource().getPlayerOrException(), -1,
                                IntegerArgumentType.getInteger(ctx, "radius"),
                                net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()))))
                    .then(Commands.literal("flatten")
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1, 24))
                            .then(Commands.argument("block", StringArgumentType.word())
                                .executes(ctx -> terrainFlatten(ctx.getSource().getPlayerOrException(),
                                    IntegerArgumentType.getInteger(ctx, "radius"),
                                    resolveBlock(StringArgumentType.getString(ctx, "block")))))))
                    .then(Commands.literal("smooth")
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1, 24))
                            .then(Commands.argument("block", StringArgumentType.word())
                                .executes(ctx -> terrainSmooth(ctx.getSource().getPlayerOrException(),
                                    IntegerArgumentType.getInteger(ctx, "radius"),
                                    resolveBlock(StringArgumentType.getString(ctx, "block"))))))))
                .then(Commands.literal("brush")
                    .then(Commands.literal("paint")
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1, 24))
                            .then(Commands.argument("block", StringArgumentType.word())
                                .executes(ctx -> brushPaint(ctx.getSource().getPlayerOrException(),
                                    IntegerArgumentType.getInteger(ctx, "radius"),
                                    resolveBlock(StringArgumentType.getString(ctx, "block"))))
                                .then(Commands.argument("x", IntegerArgumentType.integer())
                                    .then(Commands.argument("y", IntegerArgumentType.integer())
                                        .then(Commands.argument("z", IntegerArgumentType.integer())
                                            .executes(ctx -> brushPaintAt(ctx.getSource().getPlayerOrException(),
                                                IntegerArgumentType.getInteger(ctx, "radius"),
                                                resolveBlock(StringArgumentType.getString(ctx, "block")),
                                                new BlockPos(IntegerArgumentType.getInteger(ctx, "x"),
                                                    IntegerArgumentType.getInteger(ctx, "y"),
                                                    IntegerArgumentType.getInteger(ctx, "z"))))))))))
                    .then(Commands.literal("replace")
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1, 24))
                            .then(Commands.argument("from", StringArgumentType.word())
                                .then(Commands.argument("to", StringArgumentType.word())
                                    .executes(ctx -> brushReplace(ctx.getSource().getPlayerOrException(),
                                        IntegerArgumentType.getInteger(ctx, "radius"),
                                        resolveBlock(StringArgumentType.getString(ctx, "from")),
                                        resolveBlock(StringArgumentType.getString(ctx, "to"))))
                                    .then(Commands.argument("x", IntegerArgumentType.integer())
                                        .then(Commands.argument("y", IntegerArgumentType.integer())
                                            .then(Commands.argument("z", IntegerArgumentType.integer())
                                                .executes(ctx -> brushReplaceAt(ctx.getSource().getPlayerOrException(),
                                                    IntegerArgumentType.getInteger(ctx, "radius"),
                                                    resolveBlock(StringArgumentType.getString(ctx, "from")),
                                                    resolveBlock(StringArgumentType.getString(ctx, "to")),
                                                    new BlockPos(IntegerArgumentType.getInteger(ctx, "x"),
                                                        IntegerArgumentType.getInteger(ctx, "y"),
                                                        IntegerArgumentType.getInteger(ctx, "z"))))))))))))
                .then(Commands.literal("measure")
                    .executes(ctx -> measure(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("brushcube")
                    .then(Commands.argument("radius", IntegerArgumentType.integer(1, 15))
                        .then(Commands.argument("block", StringArgumentType.word())
                            .then(Commands.argument("x", IntegerArgumentType.integer())
                                .then(Commands.argument("y", IntegerArgumentType.integer())
                                    .then(Commands.argument("z", IntegerArgumentType.integer())
                                        .executes(ctx -> brushCubeAt(ctx.getSource().getPlayerOrException(),
                                            IntegerArgumentType.getInteger(ctx, "radius"),
                                            resolveBlock(StringArgumentType.getString(ctx, "block")),
                                            new BlockPos(IntegerArgumentType.getInteger(ctx, "x"),
                                                IntegerArgumentType.getInteger(ctx, "y"),
                                                IntegerArgumentType.getInteger(ctx, "z"))))))))))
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

    private static int clearMask(ServerPlayer player) {
        ServerEditorSessions.State state = ServerEditorSessions.get(player);
        state.clearLassoPoints();
        state.markFirst(null);
        state.markSecond(null);
        player.sendSystemMessage(Component.literal("Lasso selection cleared."));
        return 1;
    }

    private static int addMaskBlock(ServerPlayer player, int x, int y, int z) {
        try {
            ServerEditorSessions.get(player).addMaskBlocks(java.util.List.of(new BlockPos(x, y, z)));
            return 1;
        } catch (IllegalArgumentException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int addMaskBlocks(ServerPlayer player, String encoded) {
        try {
            String[] entries = encoded.split(";");
            if (entries.length > 16) throw new IllegalArgumentException("A mask batch is limited to 16 blocks");
            java.util.List<BlockPos> positions = new java.util.ArrayList<>(entries.length);
            for (String entry : entries) {
                String[] xyz = entry.split(",", -1);
                if (xyz.length != 3) throw new IllegalArgumentException("Invalid 3D mask coordinate");
                positions.add(new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2])));
            }
            ServerEditorSessions.get(player).addMaskBlocks(positions);
            return positions.size();
        } catch (NumberFormatException | IllegalArgumentException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int addMaskPoint(ServerPlayer player, int x, int z) {
        try {
            ServerEditorSessions.get(player).addLassoPoint(x, z);
            player.sendSystemMessage(Component.literal("Lasso point added: " + x + ", " + z));
            return 1;
        } catch (IllegalArgumentException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int finishMask(ServerPlayer player, int minY, int maxY) {
        try {
            ServerEditorSessions.State state = ServerEditorSessions.get(player);
            state.finishLasso(minY, maxY);
            SelectionMask mask = state.selectionMask();
            player.sendSystemMessage(Component.literal("Lasso selected " + mask.size()
                + " blocks across Y " + minY + ".." + maxY + ". Use Fill or Replace to edit it."));
            return 1;
        } catch (IllegalArgumentException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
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
            SelectionMask mask = state.selectionMask();
            if (mask != null) {
                EditorWorldOperations.fill(level(player), mask, block, state.history());
                player.sendSystemMessage(Component.literal("Filled " + mask.size() + " lasso-selected blocks."));
            } else {
                BlockRegion region = state.selection();
                EditorWorldOperations.fill(level(player), region, block, state.history());
                player.sendSystemMessage(Component.literal("Filled " + region.volume() + " blocks."));
            }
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
            SelectionMask mask = state.selectionMask();
            int count = mask != null
                ? EditorWorldOperations.replace(level(player), mask, from, to, state.history())
                : EditorWorldOperations.replace(level(player), state.selection(), from, to, state.history());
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


    private static int markAt(ServerPlayer player, boolean first, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        ServerEditorSessions.State state = ServerEditorSessions.get(player);
        if (first) state.markFirst(pos); else state.markSecond(pos);
        player.sendSystemMessage(Component.literal((first ? "Selection corner A" : "Selection corner B")
            + " set to " + pos.toShortString()));
        return 1;
    }

    private static int duplicate(ServerPlayer player, int x, int y, int z) {
        ServerEditorSessions.State state = ServerEditorSessions.get(player);
        try {
            BlockRegion region = state.selection();
            EditorWorldOperations.duplicate(level(player), region, x, y, z, state.history());
            player.sendSystemMessage(Component.literal("Duplicated selection by " + x + ", " + y + ", " + z + "."));
            return 1;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int mirror(ServerPlayer player, boolean alongX) {
        ServerEditorSessions.State state = ServerEditorSessions.get(player);
        try {
            EditorWorldOperations.mirror(level(player), state.selection(), alongX, state.history());
            player.sendSystemMessage(Component.literal("Mirrored selection along " + (alongX ? "X" : "Z") + "."));
            return 1;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int expand(ServerPlayer player, int amount) {
        ServerEditorSessions.State state = ServerEditorSessions.get(player);
        try {
            BlockRegion region = state.selection();
            state.markFirst(new BlockPos(region.minX() - amount, region.minY() - amount, region.minZ() - amount));
            state.markSecond(new BlockPos(region.maxX() + amount, region.maxY() + amount, region.maxZ() + amount));
            BlockRegion expanded = state.selection();
            EditorWorldOperations.checkSize(expanded);
            player.sendSystemMessage(Component.literal("Selection expanded to " + expanded.volume() + " blocks."));
            return 1;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }


    private static int shrink(ServerPlayer player, int amount) {
        ServerEditorSessions.State state = ServerEditorSessions.get(player);
        try {
            BlockRegion r = state.selection();
            if (r.volume() <= 1 || r.maxX() - r.minX() + 1 <= amount * 2
                || r.maxY() - r.minY() + 1 <= amount * 2
                || r.maxZ() - r.minZ() + 1 <= amount * 2) {
                throw new IllegalArgumentException("Shrink would make the selection empty");
            }
            state.markFirst(new BlockPos(r.minX() + amount, r.minY() + amount, r.minZ() + amount));
            state.markSecond(new BlockPos(r.maxX() - amount, r.maxY() - amount, r.maxZ() - amount));
            player.sendSystemMessage(Component.literal("Selection shrunk to " + state.selection().volume() + " blocks."));
            return 1;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int clearSelection(ServerPlayer player) {
        ServerEditorSessions.State state = ServerEditorSessions.get(player);
        state.markFirst(null);
        state.markSecond(null);
        player.sendSystemMessage(Component.literal("Selection cleared."));
        return 1;
    }

    private static int selectionInfo(ServerPlayer player) {
        try {
            BlockRegion r = ServerEditorSessions.get(player).selection();
            player.sendSystemMessage(Component.literal("Selection: "
                + (r.maxX()-r.minX()+1) + " x " + (r.maxY()-r.minY()+1) + " x "
                + (r.maxZ()-r.minZ()+1) + " (" + r.volume() + " blocks)"));
            return 1;
        } catch (IllegalStateException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int measure(ServerPlayer player) {
        try {
            BlockRegion r = ServerEditorSessions.get(player).selection();
            int sx = r.maxX() - r.minX() + 1;
            int sy = r.maxY() - r.minY() + 1;
            int sz = r.maxZ() - r.minZ() + 1;
            player.sendSystemMessage(Component.literal("Selection measure: " + sx + " x " + sy + " x " + sz
                + " = " + r.volume() + " blocks | min " + r.minX() + ", " + r.minY() + ", " + r.minZ()
                + " | max " + r.maxX() + ", " + r.maxY() + ", " + r.maxZ()));
            return 1;
        } catch (IllegalStateException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int brushCubeAt(ServerPlayer player, int radius, BlockState block, BlockPos center) {
        try {
            int count = EditorWorldOperations.paintCube(level(player), center, radius, block,
                ServerEditorSessions.get(player).history());
            player.sendSystemMessage(Component.literal("Cube brush painted " + count + " blocks."));
            return 1;
        } catch (IllegalArgumentException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int stack(ServerPlayer player, int count, int dx, int dy, int dz) {
        ServerEditorSessions.State state = ServerEditorSessions.get(player);
        try {
            BlockRegion region = state.selection();
            EditorWorldOperations.stack(level(player), region, count, dx, dy, dz, state.history());
            player.sendSystemMessage(Component.literal("Stacked " + count + " copies."));
            return 1;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int brushPaint(ServerPlayer player, int radius, BlockState block) {
        try {
            int count = EditorWorldOperations.paintSphere(level(player), player.blockPosition(), radius, block,
                ServerEditorSessions.get(player).history());
            player.sendSystemMessage(Component.literal("Painted " + count + " blocks."));
            return 1;
        } catch (IllegalArgumentException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int brushReplace(ServerPlayer player, int radius, BlockState from, BlockState to) {
        try {
            int count = EditorWorldOperations.replaceSphere(level(player), player.blockPosition(), radius, from, to,
                ServerEditorSessions.get(player).history());
            player.sendSystemMessage(Component.literal("Brush replaced " + count + " blocks."));
            return 1;
        } catch (IllegalArgumentException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }


    private static int brushPaintAt(ServerPlayer player, int radius, BlockState block, BlockPos center) {
        try {
            int count = EditorWorldOperations.paintSphere(level(player), center, radius, block,
                ServerEditorSessions.get(player).history());
            player.sendSystemMessage(Component.literal("Painted " + count + " blocks."));
            return 1;
        } catch (IllegalArgumentException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int brushReplaceAt(ServerPlayer player, int radius, BlockState from, BlockState to, BlockPos center) {
        try {
            int count = EditorWorldOperations.replaceSphere(level(player), center, radius, from, to,
                ServerEditorSessions.get(player).history());
            player.sendSystemMessage(Component.literal("Brush replaced " + count + " blocks."));
            return 1;
        } catch (IllegalArgumentException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }


    private static int smooth(ServerPlayer player) {
        ServerEditorSessions.State state = ServerEditorSessions.get(player);
        try {
            int count = EditorWorldOperations.smooth(level(player), state.selection(), state.history());
            player.sendSystemMessage(Component.literal("Smoothed " + count + " blocks."));
            return 1;
        } catch (IllegalArgumentException | IllegalStateException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }

    private static int terrain(ServerPlayer player, int direction, int radius, BlockState fill) {
        try {
            int count = EditorWorldOperations.terrainAdjust(level(player), player.blockPosition(), radius,
                direction, fill, ServerEditorSessions.get(player).history());
            player.sendSystemMessage(Component.literal((direction > 0 ? "Raised " : "Lowered ")
                + count + " terrain columns."));
            return 1;
        } catch (IllegalArgumentException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }


    private static int terrainFlatten(ServerPlayer player, int radius, BlockState fill) {
        try {
            int count = EditorWorldOperations.terrainFlatten(level(player), player.blockPosition(), radius,
                fill, ServerEditorSessions.get(player).history());
            player.sendSystemMessage(Component.literal("Flattened terrain: changed " + count + " blocks."));
            return 1;
        } catch (IllegalArgumentException ex) {
            player.sendSystemMessage(Component.literal("Axiomobile: " + ex.getMessage()));
            return 0;
        }
    }


    private static int terrainSmooth(ServerPlayer player, int radius, BlockState fill) {
        try {
            int count = EditorWorldOperations.terrainSmooth(level(player), player.blockPosition(), radius,
                fill, ServerEditorSessions.get(player).history());
            player.sendSystemMessage(Component.literal("Smoothed terrain: changed " + count + " blocks."));
            return 1;
        } catch (IllegalArgumentException ex) {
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
