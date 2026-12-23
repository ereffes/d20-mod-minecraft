package com.example.d20.core;

import java.util.ArrayList;
import java.util.List;

/** Очерёдность показа бросков на клиенте. */
public final class DiceHudState {

    public record Note(String text, int color) {}

    private final List<Note> notes = new ArrayList<>();
    private DiceView view;
    private long start;
    private int duration;
    private boolean accepting;

    public void accept(DiceView next, long now) {
        boolean busy = visible(now);
        // Крит не перебивается обычным броском, иначе его не увидеть
        if (busy && view.critical() && !next.critical()) {
            accepting = false;
            return;
        }
        // В серии действий крутим коротко, чтобы результат успевал появиться
        duration = busy ? Math.min(next.animationMillis(), RollPacing.SERIES_MILLIS) : next.animationMillis();
        view = next;
        start = now;
        notes.clear();
        accepting = true;
    }

    /** false: пояснение некуда приписать, его надо показать в чате. */
    public boolean note(Note note, long now) {
        if (!accepting || !visible(now)) return false;
        if (notes.size() == 3) notes.remove(0);
        notes.add(note);
        return true;
    }

    public boolean visible(long now) {
        return view != null && now - start < duration + RollPacing.HOLD_MILLIS;
    }

    public double progress(long now) {
        return duration <= 0 ? 1 : Math.clamp((now - start) / (double) duration, 0.0, 1.0);
    }

    public int duration() {
        return duration;
    }

    public long animationEnd() {
        return start + duration;
    }

    public DiceView view() {
        return view;
    }

    public List<Note> notes() {
        return notes;
    }

    public void clear() {
        view = null;
        notes.clear();
        accepting = false;
    }
}
