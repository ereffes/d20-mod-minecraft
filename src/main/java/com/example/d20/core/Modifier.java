package com.example.d20.core;

/** Один бонус или штраф к броску: название для игрока и значение. */
public record Modifier(String name, int value) {}
