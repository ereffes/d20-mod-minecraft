package com.example.d20;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;

import java.util.HashMap;
import java.util.Map;

/** Класс брони: удар попадает, если на кубике выпало не меньше этого числа. */
public final class ArmorClass {

    private static final int DEFAULT = 10; // мобы из других модов
    private static final Map<String, Integer> TABLE = new HashMap<>();

    static {
        // Большие и мирные: промахнуться надо постараться
        put(3, "cow mooshroom pig sheep sniffer giant");
        put(5, "chicken villager wandering_trader slime snow_golem squid glow_squid");
        // Медлительные
        put(7, "zombie zombie_villager husk drowned zombie_horse horse donkey mule llama trader_llama "
             + "camel panda strider cod salmon tropical_fish pufferfish tadpole");
        // Средние
        put(9, "skeleton stray bogged skeleton_horse creeper witch zombified_piglin piglin pillager "
             + "wolf polar_bear goat dolphin axolotl frog magma_cube ghast");
        // Шустрые или опытные бойцы
        put(11, "spider cat ocelot fox rabbit silverfish endermite vindicator evoker illusioner "
              + "hoglin zoglin guardian");
        // Вёрткие или крепкие
        put(13, "cave_spider enderman blaze bee bat parrot phantom piglin_brute wither_skeleton ravager");
        // Панцири, железо и мелкие летуны
        put(14, "turtle armadillo iron_golem shulker");
        put(15, "vex allay breeze elder_guardian ender_dragon wither");
        put(16, "warden");
    }

    private static void put(int ac, String ids) {
        for (String id : ids.split(" ")) TABLE.put(id, ac);
    }

    public static int of(LivingEntity target) {
        // У игрока КБ растёт вместе с надетой бронёй: от 10 голышом
        if (target instanceof PlayerEntity) return 10 + target.getArmor() / 3;
        return TABLE.getOrDefault(Registries.ENTITY_TYPE.getId(target.getType()).getPath(), DEFAULT);
    }
}
