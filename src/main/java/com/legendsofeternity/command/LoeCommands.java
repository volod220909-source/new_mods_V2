package com.legendsofeternity.command;

import com.legendsofeternity.player.PlayerData;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public class LoeCommands {
    // only for testing, needs cheats: /loe xp <amount>
    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("loe").requires(s -> s.hasPermission(2))
            .then(Commands.literal("xp").then(Commands.argument("amount", IntegerArgumentType.integer(1, 100000))
                .executes(ctx -> {
                    PlayerData.get(ctx.getSource().getPlayerOrException())
                        .addClassXp(IntegerArgumentType.getInteger(ctx, "amount"));
                    return 1;
                }))));
    }
}
