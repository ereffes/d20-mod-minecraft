package com.example.d20.core;

/** Всё, что панели нужно от графики. Цвета в формате ARGB. */
public interface Canvas {
    void fill(int x1, int y1, int x2, int y2, int color);

    void triangle(float x1, float y1, float x2, float y2, float x3, float y3, int color);

    /** Строка по центру cx, верхний край y. */
    void text(String text, float cx, float y, int color, float scale);

    int textWidth(String text);

    /** Перевод ключа на язык игрока. */
    String tr(String key, Object... args);
}
