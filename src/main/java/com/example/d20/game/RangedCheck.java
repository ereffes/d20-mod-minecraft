package com.example.d20.game;

import com.example.d20.ArmorClass;
import com.example.d20.core.ActionType;
import com.example.d20.core.Outcome;
import com.example.d20.core.OutcomeResolver;
import com.example.d20.core.RollResult;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Formatting;

import java.util.*;

/** Стрелы и трезубцы игрока против класса брони. */
public final class RangedCheck {

    private record Bonus(LivingEntity target, ServerPlayerEntity shooter) {}

    private RangedCheck() {}

    public static void register(Checks checks) {
        // Один снаряд бросает против одной цели один раз: отскочившую стрелу не перебросить
        Map<Entity, Map<UUID, Boolean>> decided = new WeakHashMap<>();
        List<Bonus> bonuses = new ArrayList<>();

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((target, source, amount) -> {
            if (!(source.getSource() instanceof PersistentProjectileEntity arrow)
                || !(source.getAttacker() instanceof ServerPlayerEntity sp)
                || target == sp || target instanceof ArmorStandEntity
                || !checks.applies(sp, ActionType.ATTACK)) return true;

            Map<UUID, Boolean> seen = decided.computeIfAbsent(arrow, a -> new HashMap<>());
            Boolean earlier = seen.get(target.getUuid());
            if (earlier != null) return earlier;

            RollResult roll = checks.roll(sp, ActionType.ATTACK, ArmorClass.of(target), ItemStack.EMPTY, null, target);
            Outcome outcome = roll.outcome();
            boolean hit = OutcomeResolver.hits(roll);
            seen.put(target.getUuid(), hit);

            if (outcome == Outcome.CRIT_SUCCESS) {
                bonuses.add(new Bonus(target, sp));
                Checks.say(sp, "d20mod.msg.weak_spot", Formatting.GOLD);
            } else if (outcome == Outcome.CRIT_FAIL) {
                sp.damage(sp.getServerWorld().getDamageSources().generic(), 2.0f);
                Checks.say(sp, "d20mod.msg.bowstring", Formatting.RED);
            }
            checks.extremeEvent(sp, ActionType.ATTACK, outcome, target.getBlockPos(), null);
            return hit;
        });

        // Добавочный урон после тика: внутри обработки урона цель могла бы умереть дважды
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (Bonus b : bonuses) {
                if (!b.target().isAlive()) continue;
                b.target().timeUntilRegen = 0;
                b.target().damage(b.shooter().getServerWorld().getDamageSources().playerAttack(b.shooter()),
                    checks.config().critBonusDamage);
            }
            bonuses.clear();
        });
    }
}
