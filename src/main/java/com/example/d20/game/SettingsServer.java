package com.example.d20.game;

import com.example.d20.core.ConfigurationManager;
import com.example.d20.core.SettingsMenu;
import com.example.d20.net.SettingRequestPayload;
import com.example.d20.net.SettingsPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import java.util.LinkedHashMap;
import java.util.Map;

/** Серверная сторона настроек. Права проверяются здесь, клиенту не верим. */
public final class SettingsServer {

    private SettingsServer() {}

    public static void register(ConfigurationManager configs) {
        ServerPlayNetworking.registerGlobalReceiver(SettingRequestPayload.ID, (payload, context) -> {
            var player = context.player();
            var server = player.getServer();
            // Владелец одиночного мира может менять настройки и без читов
            boolean allowed = player.hasPermissionLevel(2)
                || server.isSingleplayer() && server.isHost(player.getGameProfile());
            if (allowed && SettingsMenu.cycle(configs.get(), payload.key())) configs.save();

            Map<String, String> labels = new LinkedHashMap<>();
            for (String key : SettingsMenu.keys()) labels.put(key, SettingsMenu.label(configs.get(), key));
            context.responseSender().sendPacket(new SettingsPayload(labels, allowed));
        });
    }
}
