package com.example.d20.game;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ActionResult;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Остановка мира тем же механизмом, что и /tick freeze. Игроки не действуют, пока идёт бросок. */
public final class WorldFreezeManager {

    private int requested;
    private int unfreezeAt;
    /** true, только если заморозили мы: чужую заморозку не снимаем. */
    private boolean owns;

    /** Мир встанет в конце тика, когда последствия действия уже применены. */
    public void request(int ticks) {
        requested = Math.max(requested, ticks);
    }

    private boolean blocks(PlayerEntity player, World world) {
        return owns && !world.isClient() && !player.isSpectator()
            && player.getServer().getTickManager().isFrozen();
    }

    /** Регистрировать раньше проверок: тогда во время броска новый не начнётся. */
    public void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
            blocks(player, world) ? ActionResult.FAIL : ActionResult.PASS);
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) ->
            blocks(player, world) ? ActionResult.FAIL : ActionResult.PASS);
        UseBlockCallback.EVENT.register((player, world, hand, hit) ->
            blocks(player, world) ? ActionResult.FAIL : ActionResult.PASS);
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
            blocks(player, world) ? ActionResult.FAIL : ActionResult.PASS);
        UseItemCallback.EVENT.register((player, world, hand) -> blocks(player, world)
            ? TypedActionResult.fail(player.getStackInHand(hand))
            : TypedActionResult.pass(player.getStackInHand(hand)));
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, be) -> !blocks(player, world));

        ServerTickEvents.END_SERVER_TICK.register(this::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            requested = 0;
            owns = false;
        });
    }

    private void tick(MinecraftServer server) {
        var ticks = server.getTickManager();
        int now = server.getTicks();
        if (requested > 0) {
            if (owns) {
                unfreezeAt = Math.max(unfreezeAt, now + requested);
            } else if (!ticks.isFrozen()) {
                ticks.setFrozen(true);
                owns = true;
                unfreezeAt = now + requested;
            }
            requested = 0;
        } else if (owns && now >= unfreezeAt) {
            ticks.setFrozen(false);
            owns = false;
        }
    }
}
