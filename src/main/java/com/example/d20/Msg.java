package com.example.d20;

import com.example.d20.core.Lang;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

/** Текст, который клиент переведёт на свой язык; без мода он увидит английский. */
public final class Msg {

    private Msg() {}

    public static MutableText text(String key, Object... args) {
        return Text.translatableWithFallback(key, Lang.english(key), args);
    }
}
