package com.example.d20.game;

import com.example.d20.Msg;
import com.example.d20.core.*;
import com.example.d20.net.NotePayload;
import com.example.d20.net.RollPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.*;

/** Единая точка всех проверок: режим, настройки, бросок, показ, события. */
public final class Checks {

    private final ConfigurationManager configs;
    private final DiceEngine dice = new DiceEngine(new Random());
    private final EventRegistry events;
    private final ModifierSystem modifiers = ModifierSystem.withDefaults();
    private final Map<UUID, Integer> lastAttack = new HashMap<>();
    private final WorldFreezeManager freezer;
    /** Тик и длительность прошлого показанного броска игрока. */
    private final Map<UUID, int[]> lastShown = new HashMap<>();

    public Checks(ConfigurationManager configs, EventRegistry events, WorldFreezeManager freezer) {
        this.configs = configs;
        this.events = events;
        this.freezer = freezer;
    }

    public D20Config config() {
        return configs.get();
    }

    public boolean applies(ServerPlayerEntity p, ActionType action) {
        return !p.isSpectator() && config().isChecked(action);
    }

    /** Слишком частый клик: без этого КБ обходится спамом ударов. */
    public boolean attackReady(ServerPlayerEntity p) {
        int now = p.getServer().getTicks();
        Integer last = lastAttack.get(p.getUuid());
        if (last != null && now >= last && now - last < config().attackCooldownTicks) return false;
        lastAttack.put(p.getUuid(), now);
        return true;
    }

    public void forget(UUID player) {
        lastAttack.remove(player);
        lastShown.remove(player);
    }

    public RollResult roll(ServerPlayerEntity p, ActionType action) {
        return roll(p, action, config().dc(action), p.getMainHandStack(), null, null);
    }

    public RollResult roll(ServerPlayerEntity p, ActionType action, int dc, ItemStack tool,
                           BlockState state, Entity target) {
        RollResult result = dice.roll(dc, modifiers(p, action, tool, state, target));
        announce(p, action, result);
        return result;
    }

    /** Бросок, повторяющийся при том же seed: его нельзя перекинуть. */
    public RollResult rollSeeded(ServerPlayerEntity p, ActionType action, Entity target, long seed) {
        RollResult result = DiceEngine.seeded(seed, config().dc(action),
            modifiers(p, action, p.getMainHandStack(), null, target));
        announce(p, action, result);
        return result;
    }

    private List<Modifier> modifiers(ServerPlayerEntity p, ActionType action, ItemStack tool,
                                     BlockState state, Entity target) {
        if (!config().modifiersEnabled) return List.of();
        return modifiers.collect(new ModifierSystem.Context(p, action, tool, state, target));
    }

    /** Особое событие после крита, только в «Безумии». */
    public void extremeEvent(ServerPlayerEntity p, ActionType action, Outcome outcome, BlockPos pos, BlockState state) {
        if (!config().mode.hasExtremeEvents()) return;
        events.trigger(new EventRegistry.Context(p, action, pos, state), outcome, config(), dice);
    }

    // Бросающий с модом видит панель; остальные строку над предметами, криты ещё и в чате
    private void announce(ServerPlayerEntity p, ActionType action, RollResult r) {
        boolean crit = r.natural() == 1 || r.natural() == 20;
        Formatting color = r.natural() == 20 ? Formatting.GOLD : r.natural() == 1 ? Formatting.DARK_RED : Formatting.GRAY;
        String versus = action == ActionType.ATTACK ? "d20mod.chat.ac" : "d20mod.chat.dc";
        Text msg = Text.literal("🎲 " + p.getName().getString() + " (")
            .append(Msg.text(action.title)).append("): ")
            .formatted(Formatting.WHITE)
            .append(Text.literal(String.valueOf(r.total())).formatted(color, Formatting.BOLD))
            .append(Msg.text(versus, r.dc()).formatted(Formatting.GRAY));
        double radius = config().broadcastRadius;
        for (ServerPlayerEntity other : p.getServerWorld().getPlayers()) {
            if (other != p && other.squaredDistanceTo(p) >= radius * radius) continue;
            if (other == p && config().showOverlay && ServerPlayNetworking.canSend(p, RollPayload.ID)) {
                showPanel(p, action, r);
                continue;
            }
            other.sendMessage(msg, true);
            if (crit) other.sendMessage(msg, false);
        }
    }

    private void showPanel(ServerPlayerEntity p, ActionType action, RollResult r) {
        var server = p.getServer();
        int now = server.getTicks();
        int[] last = lastShown.get(p.getUuid());
        long since = last != null && now >= last[0] ? (now - last[0]) * 50L : -1;
        int millis = RollPacing.animationMillis(since, last == null ? 0 : last[1], config().rollMillis);
        lastShown.put(p.getUuid(), new int[]{now, millis});

        boolean freeze = !action.opensMenu() && config().freeze.applies(server.isSingleplayer(),
            server.getPlayerManager().getCurrentPlayerCount());
        if (freeze) freezer.request(RollPacing.freezeTicks(millis));
        ServerPlayNetworking.send(p, new RollPayload(new DiceView(action.title,
            p.getName().getString(), action == ActionType.ATTACK, r, millis), freeze));
    }

    public static void say(ServerPlayerEntity p, String text, Formatting f) {
        if (ServerPlayNetworking.canSend(p, NotePayload.ID)) {
            ServerPlayNetworking.send(p, new NotePayload(text, f.getColorValue()));
        } else {
            p.sendMessage(Msg.text(text).formatted(f), false);
        }
    }
}
