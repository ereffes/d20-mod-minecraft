package com.example.d20.client;

import net.minecraft.client.resource.language.I18n;
import com.example.d20.net.SettingRequestPayload;
import com.example.d20.net.SettingsPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.LinkedHashMap;
import java.util.Map;

/** Кнопки в меню паузы: режим, остановка мира и экран всех настроек. */
final class SettingsMenuClient {

    private final Map<String, String> labels = new LinkedHashMap<>();
    private boolean canChange;
    private ButtonWidget modeButton;
    private ButtonWidget freezeButton;

    Map<String, String> labels() {
        return labels;
    }

    boolean canChange() {
        return canChange;
    }

    void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            // На сервере без мода кнопок нет
            if (!(screen instanceof GameMenuScreen) || !ClientPlayNetworking.canSend(SettingRequestPayload.ID)) return;
            modeButton = button("d20mod.button.die", 6, "mode");
            freezeButton = button("d20mod.button.freeze", 28, "freeze");
            Screens.getButtons(screen).add(modeButton);
            Screens.getButtons(screen).add(freezeButton);
            Screens.getButtons(screen).add(ButtonWidget.builder(Text.translatable("d20mod.button.settings"),
                    b -> MinecraftClient.getInstance().setScreen(new SettingsScreen(screen, this)))
                .dimensions(6, 50, 160, 20).build());
            ClientPlayNetworking.send(new SettingRequestPayload(""));
        });
        ClientPlayNetworking.registerGlobalReceiver(SettingsPayload.ID, (payload, context) -> {
            labels.clear();
            labels.putAll(payload.labels());
            canChange = payload.canChange();
            update(modeButton, "mode");
            update(freezeButton, "freeze");
            if (context.client().currentScreen instanceof SettingsScreen screen) screen.refresh();
        });
    }

    /** "название|значение|аргумент" с сервера в текст на языке игрока. */
    static Text label(String packed) {
        String[] parts = packed.split("\\|", 3);
        if (parts.length < 2) return Text.literal(packed);
        String name = I18n.translate(parts[0]);
        if (!name.isEmpty()) name = Character.toUpperCase(name.charAt(0)) + name.substring(1);
        String value = parts[1].startsWith("d20mod.")
            ? I18n.translate(parts[1], parts.length > 2 ? parts[2] : "") : parts[1];
        return Text.literal(name + ": " + value);
    }

    private void update(ButtonWidget button, String key) {
        if (button == null || !labels.containsKey(key)) return;
        button.setMessage(label(labels.get(key)));
        button.active = canChange;
    }

    private static ButtonWidget button(String label, int y, String key) {
        ButtonWidget b = ButtonWidget.builder(Text.translatable(label),
                w -> ClientPlayNetworking.send(new SettingRequestPayload(key)))
            .dimensions(6, y, 160, 20).build();
        b.active = false;
        return b;
    }
}
