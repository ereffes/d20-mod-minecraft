package com.example.d20.core;

import java.util.ArrayList;
import java.util.List;

/** Панель броска: тёмная, с золотой рамкой и одним кубиком. */
public final class DicePanel {

    public static final int WIDTH = 150;

    private static final int BACK = 0xEA140F12, INSET = 0xFF221A1C, GOLD = 0xFFC9A45C, GOLD_DARK = 0xFF6E5530;
    private static final int PALE = 0xFFEDE3CC, DIM = 0xFF9C917E, GREEN = 0xFF6FD08C, RED = 0xFFE0605A;
    private static final int MODS_PER_ROW = 3;

    private DicePanel() {}

    public static int height(Canvas c, DiceHudState state, double progress) {
        int rows = (state.view().roll().modifiers().size() + MODS_PER_ROW - 1) / MODS_PER_ROW;
        int h = 154 + Math.max(1, rows) * 24;
        if (progress >= 1) {
            for (DiceHudState.Note n : state.notes()) h += wrap(c, n.text()).size() * 10;
        }
        return h;
    }

    public static void draw(Canvas c, DiceHudState state, double progress) {
        DiceView v = state.view();
        RollResult r = v.roll();
        boolean done = progress >= 1;
        int h = height(c, state, progress);
        float mid = WIDTH / 2f;

        frame(c, 0, 0, WIDTH, h);
        c.text(c.tr(v.attack() ? "d20mod.panel.armor_class" : "d20mod.panel.difficulty_class"), mid, 7, GOLD, 0.9f);
        c.text(String.valueOf(r.dc()), mid, 18, PALE, 2f);
        c.text(c.tr(v.title()), mid, 37, DIM, 0.9f);

        die(c, mid, 79, 34, r.natural(), progress, state.duration(), done ? r.natural() : 0);
        // Кубик показывает выпавшее число, итог с модификаторами подписан под ним
        if (done && !r.modifiers().isEmpty()) {
            int bonus = r.total() - r.natural();
            c.text(r.natural() + (bonus < 0 ? " - " : " + ") + Math.abs(bonus) + " = " + r.total(), mid, 116, PALE, 0.9f);
        }

        int accent = done ? accent(v) : GOLD_DARK;
        c.fill(8, 126, WIDTH - 8, 140, accent);
        c.fill(9, 127, WIDTH - 9, 139, INSET);
        String status = done ? c.tr(verdict(v)) : c.tr("d20mod.panel.waiting", v.actor());
        float scale = Math.min(0.9f, (WIDTH - 22f) / Math.max(1, c.textWidth(status)));
        c.text(status, mid, 129.5f, done ? accent : PALE, scale);

        int y = 146;
        List<Modifier> mods = r.modifiers();
        if (mods.isEmpty()) {
            c.text(c.tr("d20mod.panel.no_modifiers"), mid, y + 7, DIM, 0.8f);
            y += 24;
        }
        for (int i = 0; i < mods.size(); i += MODS_PER_ROW, y += 24) {
            int count = Math.min(MODS_PER_ROW, mods.size() - i);
            int x = (WIDTH - count * 46) / 2;
            for (int j = 0; j < count; j++, x += 46) {
                Modifier m = mods.get(i + j);
                c.fill(x + 2, y, x + 44, y + 22, GOLD_DARK);
                c.fill(x + 3, y + 1, x + 43, y + 21, INSET);
                c.text((m.value() >= 0 ? "+" : "") + m.value(), x + 23, y + 3, m.value() >= 0 ? GREEN : RED, 1f);
                String name = c.tr(m.name());
                c.text(name, x + 23, y + 13, DIM, Math.min(0.7f, 38f / Math.max(1, c.textWidth(name))));
            }
        }

        if (!done) return;
        y += 2;
        for (DiceHudState.Note n : state.notes()) {
            for (String line : wrap(c, n.text())) {
                c.text(line, mid, y, readable(n.color()), 0.85f);
                y += 10;
            }
        }
    }

    /** Тёмные цвета чата высветляем: на тёмной панели они не читаются. */
    private static int readable(int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        return 0xFF000000 | (r + (255 - r) / 3) << 16 | (g + (255 - g) / 3) << 8 | (b + (255 - b) / 3);
    }

    public static String verdict(DiceView v) {
        Outcome o = v.roll().outcome();
        if (o == Outcome.CRIT_SUCCESS) return "d20mod.verdict.crit_success";
        if (o == Outcome.CRIT_FAIL) return "d20mod.verdict.crit_fail";
        if (v.attack()) return OutcomeResolver.hits(v.roll()) ? "d20mod.verdict.hit" : "d20mod.verdict.miss";
        return switch (o) {
            case GREAT_SUCCESS -> "d20mod.verdict.great_success";
            case SUCCESS -> "d20mod.verdict.success";
            case NEUTRAL -> "d20mod.verdict.neutral";
            default -> "d20mod.verdict.fail";
        };
    }

    private static int accent(DiceView v) {
        Outcome o = v.roll().outcome();
        if (o == Outcome.CRIT_SUCCESS) return 0xFFFFD45E;
        if (o == Outcome.CRIT_FAIL) return 0xFFFF4A40;
        boolean good = v.attack() ? OutcomeResolver.hits(v.roll())
            : o == Outcome.SUCCESS || o == Outcome.GREAT_SUCCESS;
        if (good) return GREEN;
        return !v.attack() && o == Outcome.NEUTRAL ? DIM : RED;
    }

    private static void frame(Canvas c, int x1, int y1, int x2, int y2) {
        c.fill(x1, y1, x2, y2, GOLD_DARK);
        c.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, GOLD);
        c.fill(x1 + 2, y1 + 2, x2 - 2, y2 - 2, BACK);
        c.fill(x1 + 4, y1 + 4, x2 - 4, y1 + 5, GOLD_DARK);
        c.fill(x1 + 4, y2 - 5, x2 - 4, y2 - 4, GOLD_DARK);
        for (int x : new int[]{x1 + 4, x2 - 4}) {
            for (int y : new int[]{y1 + 4, y2 - 4}) {
                c.triangle(x - 4, y, x, y - 4, x + 4, y, GOLD);
                c.triangle(x - 4, y, x + 4, y, x, y + 4, GOLD);
            }
        }
    }

    /** crit: 20 золотит кубик, 1 окрашивает в красный, иначе серебро. */
    private static void die(Canvas c, float cx, float cy, float size, int value, double progress, int millis, int crit) {
        double[][][] faces = D20Geometry.faces(progress, millis);
        double k = size / D20Geometry.RADIUS;
        double[] light = D20Geometry.unit(new double[]{-0.4, 0.6, 0.7});
        int[] base = crit == 20 ? new int[]{235, 190, 90} : crit == 1 ? new int[]{190, 60, 55} : new int[]{165, 168, 185};
        List<float[]> labels = new ArrayList<>();

        for (int i = 0; i < faces.length; i++) {
            double[] n = D20Geometry.unit(D20Geometry.center(faces[i]));
            if (n[2] <= 0) continue; // задние грани не видны
            float[] x = new float[3], y = new float[3];
            for (int j = 0; j < 3; j++) {
                x[j] = (float) (cx + faces[i][j][0] * k);
                y[j] = (float) (cy - faces[i][j][1] * k);
            }
            double shade = 0.22 + 0.68 * Math.max(0, D20Geometry.dot(n, light));
            int color = 0xFF000000 | (int) (base[0] * shade) << 16 | (int) (base[1] * shade) << 8 | (int) (base[2] * shade);
            c.triangle(x[0], y[0], x[1], y[1], x[2], y[2], color);
            for (int j = 0; j < 3; j++) line(c, x[j], y[j], x[(j + 1) % 3], y[(j + 1) % 3], 0xFFD9D3C4);
            if (n[2] > 0.7) {
                double[] m = D20Geometry.center(faces[i]);
                labels.add(new float[]{(float) (cx + m[0] * k), (float) (cy - m[1] * k), i});
            }
        }
        for (float[] l : labels) {
            int face = (int) l[2];
            String s = String.valueOf(face == 0 ? value : Math.floorMod(value - 1 + face, 20) + 1);
            float scale = face == 0 ? 1.2f : 0.6f;
            c.text(s, l[0], l[1] - 4 * scale, face == 0 ? 0xFFFFFFFF : 0xFFCFC8B8, scale);
        }
    }

    private static void line(Canvas c, float x1, float y1, float x2, float y2, int color) {
        float dx = x2 - x1, dy = y2 - y1;
        float len = (float) Math.hypot(dx, dy);
        if (len < 0.01f) return;
        float ox = -dy / len * 0.3f, oy = dx / len * 0.3f;
        c.triangle(x1 + ox, y1 + oy, x2 + ox, y2 + oy, x2 - ox, y2 - oy, color);
        c.triangle(x1 + ox, y1 + oy, x2 - ox, y2 - oy, x1 - ox, y1 - oy, color);
    }

    static List<String> wrap(Canvas c, String text) {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && c.textWidth(next) * 0.85f > WIDTH - 14) {
                lines.add(line);
                line = word;
            } else {
                line = next;
            }
        }
        lines.add(line);
        return lines;
    }
}
