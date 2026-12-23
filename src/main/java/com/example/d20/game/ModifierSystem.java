package com.example.d20.game;

import com.example.d20.core.ActionType;
import com.example.d20.core.Modifier;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** Бонусы и штрафы к броску. Новый источник добавляется через register. */
public final class ModifierSystem {

    /** state и target могут быть null. */
    public record Context(ServerPlayerEntity player, ActionType action, ItemStack tool,
                          BlockState state, Entity target) {}

    private final List<Function<Context, Modifier>> sources = new ArrayList<>();

    /** Источник возвращает null, если к этому броску не относится. */
    public void register(Function<Context, Modifier> source) {
        sources.add(source);
    }

    public List<Modifier> collect(Context context) {
        return sources.stream().map(s -> s.apply(context))
            .filter(Objects::nonNull).filter(m -> m.value() != 0).toList();
    }

    public static ModifierSystem withDefaults() {
        ModifierSystem m = new ModifierSystem();
        m.register(ModifierSystem::tool);
        m.register(c -> c.player().experienceLevel >= 10
            ? new Modifier("d20mod.modifier.experience", Math.min(3, c.player().experienceLevel / 10)) : null);
        m.register(c -> c.player().getHungerManager().getFoodLevel() <= 6 && c.action() != ActionType.EAT
            ? new Modifier("d20mod.modifier.hunger", -2) : null);
        m.register(c -> c.player().getHealth() <= 6 ? new Modifier("d20mod.modifier.wounds", -1) : null);
        m.register(c -> c.player().hasStatusEffect(StatusEffects.LUCK) ? new Modifier("d20mod.modifier.luck", 2) : null);
        m.register(c -> c.player().hasStatusEffect(StatusEffects.UNLUCK) ? new Modifier("d20mod.modifier.unluck", -2) : null);
        m.register(c -> c.player().hasStatusEffect(StatusEffects.NAUSEA) ? new Modifier("d20mod.modifier.nausea", -2) : null);
        m.register(c -> c.action() == ActionType.ATTACK && c.player().hasStatusEffect(StatusEffects.STRENGTH)
            ? new Modifier("d20mod.modifier.strength", 2) : null);
        m.register(c -> c.action() == ActionType.ATTACK && c.player().hasStatusEffect(StatusEffects.WEAKNESS)
            ? new Modifier("d20mod.modifier.weakness", -2) : null);
        m.register(c -> c.action() == ActionType.ATTACK && c.player().hasStatusEffect(StatusEffects.BLINDNESS)
            ? new Modifier("d20mod.modifier.blindness", -2) : null);
        m.register(c -> mining(c) && c.player().hasStatusEffect(StatusEffects.HASTE)
            ? new Modifier("d20mod.modifier.haste", 1) : null);
        m.register(c -> mining(c) && c.player().hasStatusEffect(StatusEffects.MINING_FATIGUE)
            ? new Modifier("d20mod.modifier.fatigue", -2) : null);
        m.register(c -> mining(c) && c.player().isSubmergedInWater() ? new Modifier("d20mod.modifier.underwater", -2) : null);
        m.register(c -> c.action() == ActionType.TRADE && c.player().hasStatusEffect(StatusEffects.HERO_OF_THE_VILLAGE)
            ? new Modifier("d20mod.modifier.hero", 2) : null);
        m.register(ModifierSystem::reputation);
        return m;
    }

    private static boolean mining(Context c) {
        return c.action().isMining() || c.action() == ActionType.CHOP_WOOD || c.action() == ActionType.DIG;
    }

    private static Modifier tool(Context c) {
        ItemStack stack = c.tool();
        if (!(stack.getItem() instanceof ToolItem item)) return null;
        boolean fits;
        if (c.action() == ActionType.ATTACK) {
            fits = item instanceof SwordItem || item instanceof AxeItem;
        } else if (c.action() == ActionType.TILL) {
            fits = item instanceof HoeItem;
        } else {
            fits = mining(c) && c.state() != null && stack.getMiningSpeedMultiplier(c.state()) > 1;
        }
        // Уровень по прочности материала, чтобы работали и инструменты из других модов
        int durability = item.getMaterial().getDurability();
        int bonus = durability >= 2000 ? 4 : durability >= 1000 ? 3 : durability >= 250 ? 2 : durability >= 100 ? 1 : 0;
        return fits ? new Modifier("d20mod.modifier.tool", bonus) : null;
    }

    private static Modifier reputation(Context c) {
        if (c.action() != ActionType.TRADE || !(c.target() instanceof VillagerEntity villager)) return null;
        int rep = villager.getReputation(c.player());
        return new Modifier("d20mod.modifier.charisma", rep >= 30 ? 2 : rep > 0 ? 1 : rep < 0 ? -2 : 0);
    }
}
