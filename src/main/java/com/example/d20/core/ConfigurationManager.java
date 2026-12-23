package com.example.d20.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Загрузка и сохранение настроек. */
public final class ConfigurationManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;
    private D20Config config = new D20Config();
    private boolean broken;

    public ConfigurationManager(Path file) {
        this.file = file;
    }

    public D20Config get() {
        return config;
    }

    /** false: файл не читается; остаются прежние настройки, файл не трогаем. */
    public boolean load() {
        if (!Files.exists(file)) return save();
        try {
            D20Config read = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), D20Config.class);
            if (read == null) read = new D20Config();
            read.sanitize();
            config = read;
            broken = false;
            return true;
        } catch (IOException | RuntimeException e) {
            broken = true;
            return false;
        }
    }

    public boolean save() {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            // Испорченный файл сначала откладываем в сторону, чтобы не потерять правки
            if (broken && Files.exists(file)) {
                Files.move(file, file.resolveSibling(file.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
                broken = false;
            }
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(config), StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
