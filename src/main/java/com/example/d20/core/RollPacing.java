package com.example.d20.core;

/** Длительность анимации: в серии бросков она короче. Клиент и сервер считают одинаково. */
public final class RollPacing {

    public static final long HOLD_MILLIS = 2500;
    public static final int SERIES_MILLIS = 300;
    /** Сколько результат виден при остановленном мире после анимации. */
    public static final int RESULT_MILLIS = 500;

    private RollPacing() {}

    /** sinceLast: сколько прошло с прошлого броска, -1 если его не было. */
    public static int animationMillis(long sinceLast, int previous, int configured) {
        boolean series = sinceLast >= 0 && sinceLast < previous + HOLD_MILLIS;
        return series ? Math.min(configured, SERIES_MILLIS) : configured;
    }

    public static int freezeTicks(int animationMillis) {
        return (animationMillis + RESULT_MILLIS + 49) / 50;
    }
}
