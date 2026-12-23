package com.example.d20.core;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Настройки мода. Поля и есть формат файла config/d20mod.json. */
public final class D20Config {

    public Mode mode = Mode.CHAOS;
    /** Минимальный промежуток между ударами, в тиках. */
    public int attackCooldownTicks = 8;
    public float critBonusDamage = 10.0f;
    public boolean modifiersEnabled = true;
    public int broadcastRadius = 32;
    /** Панель с кубиками у бросающего; false: только строка над предметами. */
    public boolean showOverlay = true;
    public int rollMillis = 1100;
    public FreezePolicy freeze = FreezePolicy.SINGLEPLAYER;
    /** Шанс особого события после крита в режиме «Безумие». */
    public double critFailEventChance = 0.25;
    public double critSuccessEventChance = 0.10;
    public Map<String, Integer> difficulty = new LinkedHashMap<>();
    public Set<String> disabledActions = new LinkedHashSet<>();
    /** Веса обычных событий и вероятности редких наград по id события. */
    public Map<String, Double> eventWeights = new LinkedHashMap<>();
    public Map<String, Double> rareChances = new LinkedHashMap<>();
    public double rareMultiplier = 1.0;

    public D20Config() {
        for (ActionType a : ActionType.values()) {
            if (a != ActionType.ATTACK) difficulty.put(a.key(), a.defaultDc);
        }
    }

    public int dc(ActionType action) {
        return difficulty.getOrDefault(action.key(), action.defaultDc);
    }

    public boolean isChecked(ActionType action) {
        return mode.allows(action) && !disabledActions.contains(action.key());
    }

    /** Чинит значения после ручного редактирования файла. */
    void sanitize() {
        if (mode == null) mode = Mode.CHAOS;
        if (freeze == null) freeze = FreezePolicy.SINGLEPLAYER;
        if (difficulty == null) difficulty = new LinkedHashMap<>();
        if (disabledActions == null) disabledActions = new LinkedHashSet<>();
        difficulty.values().removeIf(v -> v == null);
        difficulty.replaceAll((k, v) -> Math.clamp(v, 1, 40));
        for (ActionType a : ActionType.values()) {
            if (a != ActionType.ATTACK) difficulty.putIfAbsent(a.key(), a.defaultDc);
        }
        attackCooldownTicks = Math.clamp(attackCooldownTicks, 0, 100);
        critBonusDamage = Float.isFinite(critBonusDamage) ? Math.clamp(critBonusDamage, 0f, 100f) : 10f;
        broadcastRadius = Math.clamp(broadcastRadius, 0, 256);
        rollMillis = Math.clamp(rollMillis, 300, 5000);
        rareMultiplier = Double.isFinite(rareMultiplier) ? Math.clamp(rareMultiplier, 0.0, 10.0) : 1.0;
        eventWeights = cleaned(eventWeights, 1000);
        rareChances = cleaned(rareChances, 1);
        critFailEventChance = probability(critFailEventChance);
        critSuccessEventChance = probability(critSuccessEventChance);
    }

    private static Map<String, Double> cleaned(Map<String, Double> map, double max) {
        if (map == null) return new LinkedHashMap<>();
        map.values().removeIf(v -> v == null || !Double.isFinite(v));
        map.replaceAll((k, v) -> Math.clamp(v, 0.0, max));
        return map;
    }

    private static double probability(double p) {
        return Double.isFinite(p) ? Math.clamp(p, 0.0, 1.0) : 0.0;
    }
}
