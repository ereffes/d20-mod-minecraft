package com.example.d20.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Пункты экрана настроек: подпись и переход к следующему значению.
 * Подпись имеет вид "название|значение|аргумент", ключи переводит клиент.
 */
public final class SettingsMenu {

    private static final int[] ROLL_MILLIS = {600, 1100, 1700, 2500};
    private static final double[] CHANCES = {0, 0.1, 0.25, 0.5, 1};
    private static final double[] MULTIPLIERS = {0, 0.5, 1, 2};

    private SettingsMenu() {}

    public static List<String> keys() {
        List<String> keys = new ArrayList<>(List.of("mode", "freeze", "overlay", "speed", "modifiers",
            "failEvents", "successEvents", "rare"));
        for (ActionType a : ActionType.values()) keys.add("action:" + a.key());
        return keys;
    }

    public static String label(D20Config c, String key) {
        return switch (key) {
            case "mode" -> "d20mod.setting.mode|" + c.mode.title;
            case "freeze" -> "d20mod.setting.freeze|" + c.freeze.title;
            case "overlay" -> "d20mod.setting.overlay|" + onOff(c.showOverlay);
            case "speed" -> "d20mod.setting.speed|d20mod.value.seconds|" + c.rollMillis / 1000.0;
            case "modifiers" -> "d20mod.setting.modifiers|" + onOff(c.modifiersEnabled);
            case "failEvents" -> "d20mod.setting.failEvents|" + percent(c.critFailEventChance);
            case "successEvents" -> "d20mod.setting.successEvents|" + percent(c.critSuccessEventChance);
            case "rare" -> "d20mod.setting.rare|x" + c.rareMultiplier;
            default -> {
                ActionType a = action(key);
                if (a == null) yield key;
                yield a.title + "|" + onOff(!c.disabledActions.contains(a.key()));
            }
        };
    }

    /** false: такого пункта нет. */
    public static boolean cycle(D20Config c, String key) {
        switch (key) {
            case "mode" -> c.mode = Mode.values()[(c.mode.ordinal() + 1) % Mode.values().length];
            case "freeze" -> c.freeze = FreezePolicy.values()[(c.freeze.ordinal() + 1) % FreezePolicy.values().length];
            case "overlay" -> c.showOverlay = !c.showOverlay;
            case "speed" -> {
                int next = ROLL_MILLIS[0];
                for (int v : ROLL_MILLIS) {
                    if (v > c.rollMillis) {
                        next = v;
                        break;
                    }
                }
                c.rollMillis = next;
            }
            case "modifiers" -> c.modifiersEnabled = !c.modifiersEnabled;
            case "failEvents" -> c.critFailEventChance = next(CHANCES, c.critFailEventChance);
            case "successEvents" -> c.critSuccessEventChance = next(CHANCES, c.critSuccessEventChance);
            case "rare" -> c.rareMultiplier = next(MULTIPLIERS, c.rareMultiplier);
            default -> {
                ActionType a = action(key);
                if (a == null) return false;
                if (!c.disabledActions.remove(a.key())) c.disabledActions.add(a.key());
            }
        }
        return true;
    }

    private static ActionType action(String key) {
        for (ActionType a : ActionType.values()) {
            if (key.equals("action:" + a.key())) return a;
        }
        return null;
    }

    private static double next(double[] values, double current) {
        for (double v : values) {
            if (v > current + 1e-9) return v;
        }
        return values[0];
    }

    private static String onOff(boolean on) {
        return on ? "d20mod.value.on" : "d20mod.value.off";
    }

    private static String percent(double p) {
        return Math.round(p * 100) + "%";
    }
}
