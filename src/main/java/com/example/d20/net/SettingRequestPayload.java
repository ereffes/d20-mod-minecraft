package com.example.d20.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Клиент серверу: переключить пункт настроек; пустая строка означает «только спросить». */
public record SettingRequestPayload(String key) implements CustomPayload {

    public static final CustomPayload.Id<SettingRequestPayload> ID =
        new CustomPayload.Id<>(Identifier.of("d20mod", "setting_request"));
    public static final PacketCodec<RegistryByteBuf, SettingRequestPayload> CODEC =
        CustomPayload.codecOf(SettingRequestPayload::write, SettingRequestPayload::read);

    private void write(RegistryByteBuf buf) {
        buf.writeString(key);
    }

    private static SettingRequestPayload read(RegistryByteBuf buf) {
        return new SettingRequestPayload(buf.readString(64));
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
