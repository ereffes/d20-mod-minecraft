package com.example.d20.game;

import com.example.d20.Msg;
import com.example.d20.core.ConfigurationManager;
import com.example.d20.core.Mode;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.util.Locale;

import static net.minecraft.server.command.CommandManager.literal;

/** /d20, /d20 mode (режим), /d20 reload */
public final class D20Command {

    private D20Command() {}

    public static void register(ConfigurationManager configs) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            var mode = literal("mode").requires(s -> s.hasPermissionLevel(2));
            for (Mode m : Mode.values()) {
                mode.then(literal(m.name().toLowerCase(Locale.ROOT)).executes(ctx -> {
                    configs.get().mode = m;
                    boolean saved = configs.save();
                    reply(ctx.getSource(), Msg.text("d20mod.command.mode", Msg.text(m.title))
                        .append(saved ? Text.empty() : Msg.text("d20mod.command.not_saved")));
                    return 1;
                }));
            }
            dispatcher.register(literal("d20")
                .executes(ctx -> {
                    reply(ctx.getSource(), Msg.text("d20mod.command.mode", Msg.text(configs.get().mode.title)));
                    return 1;
                })
                .then(mode)
                .then(literal("reload").requires(s -> s.hasPermissionLevel(2)).executes(ctx -> {
                    boolean ok = configs.load();
                    reply(ctx.getSource(), Msg.text(ok ? "d20mod.command.reloaded" : "d20mod.command.error"));
                    return ok ? 1 : 0;
                })));
        });
    }

    private static void reply(ServerCommandSource source, Text text) {
        source.sendFeedback(() -> text, false);
    }
}
