package com.example.d20.core;

import java.util.ArrayList;
import java.util.List;

/** Икосаэдр для кубика. Грань 0 в покое смотрит на зрителя вершиной вверх. */
public final class D20Geometry {

    /** Расстояние от центра до вершины. */
    public static final double RADIUS;
    /** Радиан в секунду в начале броска. */
    public static final double START_SPEED = 30;
    /** 20 граней по 3 вершины, у вершины x вправо, y вверх, z к зрителю. */
    private static final double[][][] REST;

    static {
        double f = (1 + Math.sqrt(5)) / 2;
        RADIUS = Math.sqrt(1 + f * f);
        List<double[]> v = new ArrayList<>();
        for (int a : new int[]{-1, 1}) {
            for (int b : new int[]{-1, 1}) {
                v.add(new double[]{0, a, b * f});
                v.add(new double[]{a, b * f, 0});
                v.add(new double[]{b * f, 0, a});
            }
        }
        // Грань: любые три вершины на расстоянии ребра друг от друга
        List<double[][]> faces = new ArrayList<>();
        for (int i = 0; i < 12; i++)
            for (int j = i + 1; j < 12; j++)
                for (int k = j + 1; k < 12; k++)
                    if (edge(v.get(i), v.get(j)) && edge(v.get(j), v.get(k)) && edge(v.get(i), v.get(k)))
                        faces.add(new double[][]{v.get(i), v.get(j), v.get(k)});

        double[] center = center(faces.get(0));
        double[] ez = unit(center);
        double[] top = faces.get(0)[0];
        double[] ey = unit(new double[]{top[0] - center[0], top[1] - center[1], top[2] - center[2]});
        double[] ex = cross(ey, ez);
        REST = new double[faces.size()][3][];
        for (int i = 0; i < faces.size(); i++)
            for (int j = 0; j < 3; j++) {
                double[] p = faces.get(i)[j];
                REST[i][j] = new double[]{dot(p, ex), dot(p, ey), dot(p, ez)};
            }
    }

    private D20Geometry() {}

    /** Грани в момент анимации: progress 0 начало, 1 кубик лёг. */
    public static double[][][] faces(double progress, int millis) {
        double left = 1 - Math.clamp(progress, 0.0, 1.0);
        // Начальная скорость одна при любой длительности: около 5 оборотов в секунду
        double angle = left * left * millis / 1000.0 * START_SPEED / 2;
        double[] axis = unit(new double[]{0.7, 1, 0.35});
        double cos = Math.cos(angle), sin = Math.sin(angle);
        double[][][] out = new double[REST.length][3][];
        for (int i = 0; i < REST.length; i++)
            for (int j = 0; j < 3; j++) {
                double[] p = REST[i][j], c = cross(axis, p);
                double d = dot(axis, p) * (1 - cos);
                out[i][j] = new double[]{
                    p[0] * cos + c[0] * sin + axis[0] * d,
                    p[1] * cos + c[1] * sin + axis[1] * d,
                    p[2] * cos + c[2] * sin + axis[2] * d};
            }
        return out;
    }

    public static double[] center(double[][] face) {
        return new double[]{
            (face[0][0] + face[1][0] + face[2][0]) / 3,
            (face[0][1] + face[1][1] + face[2][1]) / 3,
            (face[0][2] + face[1][2] + face[2][2]) / 3};
    }

    public static double[] unit(double[] a) {
        double l = Math.sqrt(dot(a, a));
        return new double[]{a[0] / l, a[1] / l, a[2] / l};
    }

    public static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static boolean edge(double[] a, double[] b) {
        double x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2];
        return Math.abs(x * x + y * y + z * z - 4) < 1e-6;
    }
}
