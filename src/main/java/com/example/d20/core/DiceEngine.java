package com.example.d20.core;

import java.util.List;
import java.util.random.RandomGenerator;

/** Единственный генератор бросков в моде. Вызывается только на сервере. */
public final class DiceEngine {

    private final RandomGenerator random;

    public DiceEngine(RandomGenerator random) {
        this.random = random;
    }

    public RollResult roll(int dc, List<Modifier> modifiers) {
        return new RollResult(random.nextInt(20) + 1, modifiers, dc);
    }

    public static RollResult seeded(long seed, int dc, List<Modifier> modifiers) {
        return new RollResult(new java.util.SplittableRandom(seed).nextInt(20) + 1, modifiers, dc);
    }

    /** Отдельная проверка вероятности для редких событий. */
    public boolean chance(double probability) {
        return random.nextDouble() < probability;
    }

    public double fraction() {
        return random.nextDouble();
    }

    public int index(int size) {
        return random.nextInt(size);
    }
}
