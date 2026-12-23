package com.example.d20.net;

import com.example.d20.core.DiceView;
import com.example.d20.core.Modifier;
import com.example.d20.core.RollResult;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Сервер клиенту: готовый бросок для показа. */
public record RollPayload(DiceView view, boolean freeze) implements CustomPayload {

    public static final CustomPayload.Id<RollPayload> ID = new CustomPayload.Id<>(Identifier.of("d20mod", "roll"));
    public static final PacketCodec<RegistryByteBuf, RollPayload> CODEC =
        CustomPayload.codecOf(RollPayload::write, RollPayload::read);

    private void write(RegistryByteBuf buf) {
        buf.writeString(view.title());
        buf.writeString(view.actor());
        buf.writeBoolean(view.attack());
        buf.writeVarInt(view.roll().natural());
        buf.writeInt(view.roll().dc());
        buf.writeVarInt(view.roll().modifiers().size());
        for (Modifier m : view.roll().modifiers()) {
            buf.writeString(m.name());
            buf.writeInt(m.value());
        }
        buf.writeVarInt(view.animationMillis());
        buf.writeBoolean(freeze);
    }

    private static RollPayload read(RegistryByteBuf buf) {
        String title = buf.readString();
        String actor = buf.readString();
        boolean attack = buf.readBoolean();
        int natural = buf.readVarInt();
        int dc = buf.readInt();
        int count = buf.readVarInt();
        List<Modifier> mods = new ArrayList<>();
        for (int i = 0; i < count; i++) mods.add(new Modifier(buf.readString(), buf.readInt()));
        DiceView view = new DiceView(title, actor, attack, new RollResult(natural, mods, dc), buf.readVarInt());
        return new RollPayload(view, buf.readBoolean());
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
