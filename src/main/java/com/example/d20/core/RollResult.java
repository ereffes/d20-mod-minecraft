package com.example.d20.core;

import java.util.List;

/** Результат одного броска. Для атаки в dc лежит класс брони цели. */
public record RollResult(int natural, List<Modifier> modifiers, int dc) {

    public RollResult {
        modifiers = List.copyOf(modifiers);
    }

    public int total() {
        return natural + modifiers.stream().mapToInt(Modifier::value).sum();
    }

    public Outcome outcome() {
        return OutcomeResolver.resolve(natural, total(), dc);
    }
}
