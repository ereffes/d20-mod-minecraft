package com.example.d20.core;

/**
 * Описание события. chance у RARE это отдельная вероятность после крита,
 * у остальных вес при выборе. cooldownSeconds ограничивает повтор для игрока.
 */
public record EventDef(String id, String title, String description, EventCategory category,
                       Outcome trigger, double chance, int cooldownSeconds) {

    public boolean rare() {
        return category == EventCategory.RARE;
    }
}
