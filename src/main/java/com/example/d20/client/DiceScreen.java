package com.example.d20.client;

import com.example.d20.core.DiceHudState;
import com.example.d20.core.RollPacing;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/**
 * Пустой экран на время броска: игрок не двигается и не нажимает.
 * Саму панель рисует HUD под ним, мир останавливает сервер.
 */
final class DiceScreen extends Screen {

    private final DiceHudState state;

    DiceScreen(DiceHudState state) {
        super(Text.literal("D20"));
        this.state = state;
    }

    @Override
    public boolean shouldPause() {
        return false; // пауза игры вызывала бы сохранение мира на каждый бросок
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // без затемнения и размытия
    }

    @Override
    public void tick() {
        long now = Util.getMeasuringTimeMs();
        if (!state.visible(now) || now >= state.animationEnd() + RollPacing.RESULT_MILLIS) close();
    }
}
