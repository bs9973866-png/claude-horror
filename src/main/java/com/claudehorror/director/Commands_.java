package com.claudehorror.director;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.function.Consumer;

/** /doppel commands for testing. */
public class Commands_ {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("doppel").requires(s -> s.hasPermission(2))
                .then(Commands.literal("stage").then(Commands.argument("n", IntegerArgumentType.integer(0, 4))
                        .executes(c -> run(c, p -> Director.setStage(p, IntegerArgumentType.getInteger(c, "n"))))))
                .then(Commands.literal("stalk").executes(c -> run(c, Director::stalk)))
                .then(Commands.literal("behind").executes(c -> run(c, Director::lurkBehind)))
                .then(Commands.literal("chase").executes(c -> run(c, Director::chase)))
                .then(Commands.literal("scare").executes(c -> run(c, p -> Fx.jumpscare(p, 35))))
                .then(Commands.literal("house").executes(c -> run(c,
                        p -> House.build(p.serverLevel(), p.blockPosition().offset(0, -1, 6)))))
                .then(Commands.literal("sign").executes(c -> run(c, Haunt::sign)))
                .then(Commands.literal("text").executes(c -> run(c, Haunt::text)))
                .then(Commands.literal("files").executes(c -> run(c, Haunt::files)))
                .then(Commands.literal("silence").executes(c -> run(c, Haunt::silence)))
                .then(Commands.literal("disconnect").executes(c -> run(c,
                        p -> Haunt.glitch(p, com.claudehorror.client.Arg.DISCONNECT, ""))))
                .then(Commands.literal("reset").executes(c -> run(c, p -> {
                    Director.data(p).getAllKeys().stream().toList().forEach(Director.data(p)::remove);
                }))));
    }

    private static int run(CommandContext<CommandSourceStack> c, Consumer<ServerPlayer> action)
            throws CommandSyntaxException {
        action.accept(c.getSource().getPlayerOrException());
        return 1;
    }
}
