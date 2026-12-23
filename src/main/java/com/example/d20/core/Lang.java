package com.example.d20.core;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** Английский текст из en_us.json: запасной вариант для клиентов без мода. */
public final class Lang {

    private static final Map<?, ?> ENGLISH = load();

    private Lang() {}

    public static String english(String key) {
        Object text = ENGLISH.get(key);
        return text == null ? key : text.toString();
    }

    private static Map<?, ?> load() {
        var stream = Lang.class.getResourceAsStream("/assets/d20mod/lang/en_us.json");
        if (stream == null) return Map.of();
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, Map.class);
        } catch (IOException e) {
            return Map.of();
        }
    }
}
