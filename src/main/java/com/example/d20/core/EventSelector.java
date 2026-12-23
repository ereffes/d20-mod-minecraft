package com.example.d20.core;

import java.util.List;

/** Выбирает событие после крита из тех, что подходят по контексту. */
public final class EventSelector {

    private EventSelector() {}

    /** null: в этот раз без события. */
    public static EventDef select(List<EventDef> eligible, D20Config config, Outcome outcome, DiceEngine dice) {
        if (outcome != Outcome.CRIT_FAIL && outcome != Outcome.CRIT_SUCCESS) return null;
        List<EventDef> fit = eligible.stream().filter(e -> e.trigger() == outcome).toList();

        // Редкие награды проверяются своей вероятностью, независимо от обычных событий
        for (EventDef e : fit) {
            if (e.rare() && dice.chance(config.rareChances.getOrDefault(e.id(), e.chance()) * config.rareMultiplier)) {
                return e;
            }
        }
        double gate = outcome == Outcome.CRIT_FAIL ? config.critFailEventChance : config.critSuccessEventChance;
        if (!dice.chance(gate)) return null;

        double total = fit.stream().filter(e -> !e.rare()).mapToDouble(e -> weight(config, e)).sum();
        if (total <= 0) return null;
        double point = dice.fraction() * total;
        EventDef last = null;
        for (EventDef e : fit) {
            if (e.rare() || weight(config, e) <= 0) continue;
            last = e;
            point -= weight(config, e);
            if (point < 0) break;
        }
        return last;
    }

    private static double weight(D20Config config, EventDef e) {
        return config.eventWeights.getOrDefault(e.id(), e.chance());
    }
}
