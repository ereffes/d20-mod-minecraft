package com.example.d20.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Сервер клиенту: последствие последнего броска. */
public record NotePayload(String text, int color) implements CustomPayload {

    public static final CustomPayload.Id<NotePayload> ID = new CustomPayload.Id<>(Identifier.of("d20mod", "note"));
    public static final PacketCodec<RegistryByteBuf, NotePayload> CODEC =
        CustomPayload.codecOf(NotePayload::write, NotePayload::read);

    private void write(RegistryByteBuf buf) {
        buf.writeString(text);
        buf.writeInt(color);
    }

    private static NotePayload read(RegistryByteBuf buf) {
        return new NotePayload(buf.readString(), buf.readInt());
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
