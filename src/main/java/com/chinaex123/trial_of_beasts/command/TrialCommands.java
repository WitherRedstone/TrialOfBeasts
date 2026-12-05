package com.chinaex123.trial_of_beasts.command;

import com.chinaex123.trial_of_beasts.data.TrialReloadListener;
import com.chinaex123.trial_of_beasts.server.TrialManager;
import com.chinaex123.trial_of_beasts.server.TrialProgress;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class TrialCommands {

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("trialofbeasts")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("open")
                        .executes(context -> open(context.getSource(), null))
                        .then(Commands.argument("board", StringArgumentType.string())
                                .executes(context -> open(context.getSource(),
                                        StringArgumentType.getString(context, "board")))))
                .then(Commands.literal("leave")
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            TrialManager.leave(player);
                            return 1;
                        }))
                .then(Commands.literal("coins")
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            context.getSource().sendSuccess(() -> Component.translatable(
                                    "command.trial_of_beasts.coins", TrialProgress.getCoins(player)), false);
                            return 1;
                        })
                        .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                .executes(context -> {
                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                    int amount = IntegerArgumentType.getInteger(context, "amount");
                                    TrialProgress.setCoins(player, amount);
                                    context.getSource().sendSuccess(() -> Component.translatable(
                                            "command.trial_of_beasts.coins_set", amount), false);
                                    return 1;
                                })))
                .then(Commands.literal("boards")
                        .executes(context -> {
                            StringBuilder names = new StringBuilder();
                            TrialReloadListener.all().forEach(board -> {
                                if (!names.isEmpty()) {
                                    names.append(", ");
                                }
                                names.append(board.id());
                            });
                            String result = names.isEmpty() ? "(none)" : names.toString();
                            context.getSource().sendSuccess(() -> Component.literal(result), false);
                            return 1;
                        })));
    }

    private static int open(CommandSourceStack source, String boardId) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (boardId == null) {
            TrialManager.openSelection(player);
        } else {
            ResourceLocation id = ResourceLocation.tryParse(boardId);
            if (id == null) {
                source.sendFailure(Component.literal("Invalid board id: " + boardId));
                return 0;
            }
            TrialManager.openBoard(player, id);
        }
        return 1;
    }
}
