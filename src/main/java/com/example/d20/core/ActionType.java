package com.example.d20.core;

/** Все проверяемые действия. Новое действие добавляется строкой здесь. */
public enum ActionType {
    ATTACK("d20mod.action.attack", 10),          // вместо этой сложности берётся КБ цели
    MINE_ORE("d20mod.action.mine_ore", 15),
    MINE_STONE("d20mod.action.mine_stone", 10),
    CHOP_WOOD("d20mod.action.chop_wood", 10),
    DIG("d20mod.action.dig", 8),
    HARVEST("d20mod.action.harvest", 8),
    LEAVES("d20mod.action.leaves", 6),
    BREAK_OTHER("d20mod.action.break_other", 10),
    TILL("d20mod.action.till", 8),
    PLANT("d20mod.action.plant", 8),
    BONE_MEAL("d20mod.action.bone_meal", 10),
    OPEN_CHEST("d20mod.action.open_chest", 12),
    EAT("d20mod.action.eat", 5),
    THROW("d20mod.action.throw", 10),
    TRADE("d20mod.action.trade", 12),
    CRAFT("d20mod.action.craft", 8);

    public final String title;
    public final int defaultDc;

    ActionType(String title, int defaultDc) {
        this.title = title;
        this.defaultDc = defaultDc;
    }

    /** Ключ в файле настроек. */
    public String key() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Действия в открытом меню мир не останавливают. */
    public boolean opensMenu() {
        return this == OPEN_CHEST || this == TRADE || this == CRAFT;
    }

    public boolean isMining() {
        return this == MINE_ORE || this == MINE_STONE;
    }
}
