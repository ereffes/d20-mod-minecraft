package com.example.d20.game;

import com.example.d20.Msg;
import com.example.d20.ArmorClass;
import com.example.d20.core.ActionType;
import com.example.d20.core.Outcome;
import com.example.d20.core.OutcomeResolver;
import com.example.d20.core.RollResult;
import com.example.d20.net.RollPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonPart;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;

/** Удар по существу против класса брони. */
public final class AttackCheck {

    private AttackCheck() {}

    public static void register(Checks checks) {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!(world instanceof ServerWorld sw) || !(player instanceof ServerPlayerEntity sp)) return ActionResult.PASS;

            // У дракона бьют по частям тела, а КБ берём у самого дракона
            LivingEntity target = entity instanceof EnderDragonPart part ? part.owner
                : entity instanceof LivingEntity living ? living : null;
            if (target == null || target instanceof ArmorStandEntity) return ActionResult.PASS;
            if (!checks.applies(sp, ActionType.ATTACK)) return ActionResult.PASS;
            if (!checks.attackReady(sp)) return ActionResult.FAIL;

            RollResult roll = checks.roll(sp, ActionType.ATTACK, ArmorClass.of(target),
                sp.getStackInHand(hand), null, target);
            Outcome outcome = roll.outcome();
            ActionResult result = ActionResult.PASS;

            if (outcome == Outcome.CRIT_SUCCESS) {
                entity.damage(sw.getDamageSources().playerAttack(sp), checks.config().critBonusDamage);
                // Без этого неуязвимость после урона съест обычный удар
                target.timeUntilRegen = 0;
                Checks.say(sp, "d20mod.msg.double_hit", Formatting.GOLD);
            } else if (outcome == Outcome.CRIT_FAIL) {
                sp.damage(sw.getDamageSources().generic(), 2.0f);
                Checks.say(sp, "d20mod.msg.self_hit", Formatting.RED);
                result = ActionResult.FAIL;
            } else if (!OutcomeResolver.hits(roll)) {
                // С панелью промах виден на ней, строка выдала бы результат раньше анимации
                if (!checks.config().showOverlay || !ServerPlayNetworking.canSend(sp, RollPayload.ID)) {
                    sp.sendMessage(Msg.text("d20mod.msg.miss", target.getName(), roll.total(), roll.dc()).formatted(Formatting.GRAY), true);
                }
                result = ActionResult.FAIL;
            }
            checks.extremeEvent(sp, ActionType.ATTACK, outcome, target.getBlockPos(), null);
            return result;
        });
    }
}
