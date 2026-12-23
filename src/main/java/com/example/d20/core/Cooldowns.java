package com.example.d20.core;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Паузы между повторами событий, в тиках сервера. */
public final class Cooldowns {

    private final Map<String, Long> until = new HashMap<>();

    public boolean ready(UUID player, String id, long now) {
        return now >= until.getOrDefault(player + ":" + id, 0L);
    }

    public void start(UUID player, String id, long now, long ticks) {
        until.values().removeIf(end -> end <= now); // истёкшее не храним
        if (ticks > 0) until.put(player + ":" + id, now + ticks);
    }

    public void clear() {
        until.clear();
    }
}
