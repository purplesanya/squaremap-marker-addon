package com.example.mapaddon;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

// Text Imports
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class MarkerCommand {

    private static final Set<String> VALID_COLORS = new HashSet<>(Arrays.asList(
            "red", "green", "blue", "yellow", "orange", "purple", "white", "black",
            "cyan", "magenta", "pink", "brown", "gray", "light_blue"
    ));

    private static final Set<String> CATEGORIES = new HashSet<>(Arrays.asList(
            "Default", "Bases", "Shops", "Farms", "Danger", "POIs"
    ));

    // Suggests styles for the start of the command
    private static final SuggestionProvider<ServerCommandSource> SMART_SUGGESTIONS = (context, builder) -> {
        for (String color : VALID_COLORS) builder.suggest(color);
        builder.suggest("https://");
        return builder.buildFuture();
    };

    private static final SuggestionProvider<ServerCommandSource> DEL_SUGGESTIONS = (context, builder) -> {
        for (String name : SquaremapHelper.getMarkerNames()) {
            if (name.contains(" ")) builder.suggest("\"" + name + "\"");
            else builder.suggest(name);
        }
        return builder.buildFuture();
    };

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {

        // Command: /addmark <everything else...>
        // We use GreedyString to accept URLs without quotes
        dispatcher.register(CommandManager.literal("addmark")
                .then(CommandManager.argument("args", StringArgumentType.greedyString())
                        .suggests(SMART_SUGGESTIONS)
                        .executes(MarkerCommand::executeAdd))
        );

        // Command: /delmark <name>
        dispatcher.register(CommandManager.literal("delmark")
                .then(CommandManager.argument("name", StringArgumentType.greedyString())
                        .suggests(DEL_SUGGESTIONS)
                        .executes(MarkerCommand::executeDelete))
        );

        // Command: /listmarks
        dispatcher.register(CommandManager.literal("listmarks")
                .executes(MarkerCommand::executeList)
        );
    }

    private static int executeAdd(CommandContext<ServerCommandSource> context) {
        try {
            ServerCommandSource source = context.getSource();
            ServerPlayerEntity player = source.getPlayer();
            if (player == null) return 0;

            String fullArgs = StringArgumentType.getString(context, "args");

            // Defaults
            String style = "red";
            String category = "Default";
            String name = fullArgs;

            // Split the input by spaces to analyze parts
            String[] parts = fullArgs.split(" ");
            int nameStartIndex = 0;

            // --- PARSING LOGIC ---
            if (parts.length > 0) {
                String first = parts[0];
                boolean isUrl = first.startsWith("http://") || first.startsWith("https://");
                boolean isColor = VALID_COLORS.contains(first.toLowerCase());

                // Check 1st Word: Is it a Style (Color or URL)?
                if (isUrl || isColor) {
                    style = first;
                    nameStartIndex = 1; // Name might start after this

                    // Check 2nd Word: Is it a Category?
                    if (parts.length > 1) {
                        String second = parts[1];
                        // Case-insensitive check for category
                        for (String cat : CATEGORIES) {
                            if (cat.equalsIgnoreCase(second)) {
                                category = cat; // Use the properly capitalized version
                                nameStartIndex = 2; // Name starts after category
                                break;
                            }
                        }
                    }
                }
            }

            // Reconstruct the name from the remaining words
            if (nameStartIndex < parts.length) {
                StringBuilder sb = new StringBuilder();
                for (int i = nameStartIndex; i < parts.length; i++) {
                    sb.append(parts[i]).append(" ");
                }
                name = sb.toString().trim();
            } else {
                // If they typed ONLY "red Bases", use that as the name if no name provided?
                // Or just default to "Marker". Let's keep it safe:
                if (name.isEmpty()) name = "Marker";
            }

            BlockPos pos = player.getBlockPos();
            SquaremapHelper.createMarker(source.getWorld(), pos, name, style, category, player.getName().getString());

            final String fCat = category;
            source.sendFeedback(() -> Text.of("§aMarker Added! Layer: " + fCat), false);

        } catch (Exception e) { e.printStackTrace(); }
        return 1;
    }

    private static int executeDelete(CommandContext<ServerCommandSource> context) {
        try {
            ServerCommandSource source = context.getSource();
            String rawName = StringArgumentType.getString(context, "name");
            String cleanName = rawName;
            if (rawName.length() >= 2 && rawName.startsWith("\"") && rawName.endsWith("\"")) {
                cleanName = rawName.substring(1, rawName.length() - 1);
            }

            boolean success = SquaremapHelper.deleteMarker(cleanName);
            if (success) source.sendFeedback(() -> Text.of("§cDeleted: " + rawName), false);
            else source.sendFeedback(() -> Text.of("§eNot Found: " + rawName), false);
        } catch (Exception e) { e.printStackTrace(); }
        return 1;
    }

    private static int executeList(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        source.sendFeedback(() -> Text.literal("--- Marker List ---").formatted(Formatting.GOLD), false);

        for (MarkerData.SavedMarker m : SquaremapHelper.getMarkerData().markers) {
            MutableText entry = Text.literal(" " + m.name + " ").formatted(Formatting.WHITE);
            entry.append(Text.literal("(" + m.category + ") ").formatted(Formatting.GRAY));

            // 1.21.8 Compatible Click Event
            MutableText deleteBtn = Text.literal("[DELETE]")
                    .formatted(Formatting.RED)
                    .styled(style -> style
                            .withClickEvent(new ClickEvent.RunCommand("/delmark \"" + m.name + "\""))
                            .withHoverEvent(new HoverEvent.ShowText(Text.of("Click to delete")))
                    );

            entry.append(deleteBtn);
            source.sendFeedback(() -> entry, false);
        }
        return 1;
    }
}