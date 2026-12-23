package com.example.d20.core;

/** Определяет исход. Натуральные 1 и 20 сильнее любых модификаторов. */
public final class OutcomeResolver {

    private OutcomeResolver() {}

    public static Outcome resolve(int natural, int total, int dc) {
        if (natural == 1) return Outcome.CRIT_FAIL;
        if (natural == 20) return Outcome.CRIT_SUCCESS;
        int margin = total - dc;
        if (margin >= 7) return Outcome.GREAT_SUCCESS;
        if (margin >= 0) return Outcome.SUCCESS;
        if (margin >= -5) return Outcome.NEUTRAL;
        return Outcome.FAIL;
    }

    /** Сколько лишних копий добычи даёт крит: обычно одну, при большом запасе две. */
    public static int extraCopies(RollResult roll) {
        if (roll.natural() != 20) return 0;
        return roll.total() - roll.dc() >= 14 ? 2 : 1;
    }

    /** Попадание по классу брони: промежуточных исходов нет. */
    public static boolean hits(RollResult roll) {
        if (roll.natural() == 1) return false;
        return roll.natural() == 20 || roll.total() >= roll.dc();
    }
}
