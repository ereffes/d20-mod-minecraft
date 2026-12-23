package com.example.d20.client;

import net.minecraft.client.resource.language.I18n;
import com.example.d20.core.DiceHudState;
import com.example.d20.core.DicePanel;
import com.example.d20.net.NotePayload;
import com.example.d20.net.RollPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/** Клиентская часть: принимает броски и рисует панель справа. */
public class D20Client implements ClientModInitializer {

    private final DiceHudState state = new DiceHudState();

    @Override
    public void onInitializeClient() {
        new SettingsMenuClient().register();
        ClientPlayNetworking.registerGlobalReceiver(RollPayload.ID, (payload, context) -> {
            state.accept(payload.view(), Util.getMeasuringTimeMs());
            // Чужое открытое окно (смерть, инвентарь) не подменяем
            if (payload.freeze() && context.client().currentScreen == null) {
                context.client().setScreen(new DiceScreen(state));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(NotePayload.ID, (payload, context) -> {
            String text = I18n.translate(payload.text());
            DiceHudState.Note note = new DiceHudState.Note(text, payload.color());
            if (!state.note(note, Util.getMeasuringTimeMs())) {
                context.player().sendMessage(Text.literal(text).withColor(payload.color()), false);
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> state.clear());
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> render(drawContext));
    }

    private void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        long now = Util.getMeasuringTimeMs();
        if (client.options.hudHidden || !state.visible(now)) return;

        MinecraftCanvas canvas = new MinecraftCanvas(context, client.textRenderer);
        double progress = state.progress(now);
        int height = DicePanel.height(canvas, state, progress);
        float scale = Math.min(1f, (context.getScaledWindowHeight() - 8f) / height);

        context.getMatrices().push();
        context.getMatrices().translate(context.getScaledWindowWidth() - DicePanel.WIDTH * scale - 6,
            (context.getScaledWindowHeight() - height * scale) / 2f, 0);
        context.getMatrices().scale(scale, scale, 1);
        DicePanel.draw(canvas, state, progress);
        context.getMatrices().pop();
    }
}
