package com.example.d20.core;

/** Когда останавливать мир на время броска. */
public enum FreezePolicy {
    NEVER("d20mod.freeze.never"),
    SINGLEPLAYER("d20mod.freeze.singleplayer"),
    ALWAYS("d20mod.freeze.always");

    public final String title;

    FreezePolicy(String title) {
        this.title = title;
    }

    /** Мир, открытый по сети, с гостями считается мультиплеером. */
    public boolean applies(boolean singleplayer, int players) {
        return this == ALWAYS || this == SINGLEPLAYER && singleplayer && players <= 1;
    }
}
