package com.example.d20.client;

import com.example.d20.net.SettingRequestPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.Map;

/** Все настройки мода кнопками в три колонки. */
final class SettingsScreen extends Screen {

    private final Screen parent;
    private final SettingsMenuClient menu;

    SettingsScreen(Screen parent, SettingsMenuClient menu) {
        super(Text.translatable("d20mod.screen.settings"));
        this.parent = parent;
        this.menu = menu;
    }

    @Override
    protected void init() {
        int i = 0;
        for (Map.Entry<String, String> entry : menu.labels().entrySet()) {
            int x = width / 2 - 156 + (i % 3) * 105;
            int y = 22 + (i / 3) * 23;
            ButtonWidget button = ButtonWidget.builder(SettingsMenuClient.label(entry.getValue()),
                    b -> ClientPlayNetworking.send(new SettingRequestPayload(entry.getKey())))
                .dimensions(x, y, 102, 20).build();
            button.active = menu.canChange();
            addDrawableChild(button);
            i++;
        }
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), b -> close())
            .dimensions(width / 2 - 75, 22 + ((i + 2) / 3) * 23 + 2, 150, 20).build());
    }

    /** Пришли новые подписи с сервера. */
    void refresh() {
        clearAndInit();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 8, 0xFFFFFF);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
