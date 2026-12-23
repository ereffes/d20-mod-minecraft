package com.example.d20.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.LinkedHashMap;
import java.util.Map;

/** Сервер клиенту: пункты настроек с подписями и можно ли их менять. */
public record SettingsPayload(Map<String, String> labels, boolean canChange) implements CustomPayload {

    public static final CustomPayload.Id<SettingsPayload> ID =
        new CustomPayload.Id<>(Identifier.of("d20mod", "settings"));
    public static final PacketCodec<RegistryByteBuf, SettingsPayload> CODEC =
        CustomPayload.codecOf(SettingsPayload::write, SettingsPayload::read);

    private void write(RegistryByteBuf buf) {
        buf.writeVarInt(labels.size());
        labels.forEach((key, label) -> {
            buf.writeString(key);
            buf.writeString(label);
        });
        buf.writeBoolean(canChange);
    }

    private static SettingsPayload read(RegistryByteBuf buf) {
        int count = buf.readVarInt();
        Map<String, String> labels = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) labels.put(buf.readString(), buf.readString());
        return new SettingsPayload(labels, buf.readBoolean());
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
