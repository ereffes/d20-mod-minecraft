package com.example.d20.game;

import com.example.d20.core.*;
import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Реестр особых событий режима «Безумие». Новое событие добавляется вызовом register. */
public final class EventRegistry {

    /** state может быть null. */
    public record Context(ServerPlayerEntity player, ActionType action, BlockPos pos, BlockState state) {}

    private record Entry(EventDef def, Predicate<Context> condition, Consumer<Context> effect) {}

    private final Map<String, Entry> events = new LinkedHashMap<>();
    private final Cooldowns cooldowns = new Cooldowns();

    public void register(EventDef def, Predicate<Context> condition, Consumer<Context> effect) {
        if (events.put(def.id(), new Entry(def, condition, effect)) != null) {
            throw new IllegalStateException("Duplicate event: " + def.id());
        }
    }

    /** Дописывает в настройки вероятности событий, которых там ещё нет. */
    public boolean fillDefaults(D20Config config) {
        boolean changed = false;
        for (Entry e : events.values()) {
            var table = e.def().rare() ? config.rareChances : config.eventWeights;
            changed |= table.putIfAbsent(e.def().id(), e.def().chance()) == null;
        }
        return changed;
    }

    public void reset() {
        cooldowns.clear();
    }

    void trigger(Context context, Outcome outcome, D20Config config, DiceEngine dice) {
        var uuid = context.player().getUuid();
        long now = context.player().getServer().getTicks();
        List<EventDef> eligible = events.values().stream()
            .filter(e -> cooldowns.ready(uuid, e.def().id(), now) && e.condition().test(context))
            .map(Entry::def).toList();
        EventDef picked = EventSelector.select(eligible, config, outcome, dice);
        if (picked == null) return;
        cooldowns.start(uuid, picked.id(), now, picked.cooldownSeconds() * 20L);
        events.get(picked.id()).effect().accept(context);
    }
}
