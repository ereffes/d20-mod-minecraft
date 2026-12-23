package com.example.d20.core;

/** Три режима сложности. */
public enum Mode {
    ADVENTURE("d20mod.mode.adventure"),
    CHAOS("d20mod.mode.chaos"),
    MADNESS("d20mod.mode.madness");

    public final String title;

    Mode(String title) {
        this.title = title;
    }

    public boolean allows(ActionType action) {
        return this != ADVENTURE || action == ActionType.ATTACK || action == ActionType.TRADE;
    }

    public boolean hasExtremeEvents() {
        return this == MADNESS;
    }
}
