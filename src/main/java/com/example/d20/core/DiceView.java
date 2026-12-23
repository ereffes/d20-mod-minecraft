package com.example.d20.core;

/** Что показать на панели. Бросок уже сделан сервером, клиент его только рисует. */
public record DiceView(String title, String actor, boolean attack, RollResult roll, int animationMillis) {

    public boolean critical() {
        return roll.natural() == 1 || roll.natural() == 20;
    }
}
