package com.example.d20.game;

import com.example.d20.core.ActionType;
import com.example.d20.core.Outcome;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Formatting;
import net.minecraft.util.TypedActionResult;

/** Еда и бросаемые предметы. */
public final class ItemCheck {

    private static Checks checks;

    private ItemCheck() {}

    public static void register(Checks instance) {
        checks = instance;
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack held = player.getStackInHand(hand);
            if (world.isClient() || !(player instanceof ServerPlayerEntity sp)) return TypedActionResult.pass(held);

            boolean thrown = (held.isOf(Items.SNOWBALL) || held.isOf(Items.EGG) || held.isOf(Items.ENDER_PEARL))
                && !sp.getItemCooldownManager().isCoolingDown(held.getItem());
            if (!thrown || !checks.applies(sp, ActionType.THROW)) return TypedActionResult.pass(held);

            Outcome outcome = checks.roll(sp, ActionType.THROW).outcome();
            checks.extremeEvent(sp, ActionType.THROW, outcome, sp.getBlockPos(), null);
            if (outcome == Outcome.CRIT_SUCCESS) {
                sp.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 1));
                Checks.say(sp, "d20mod.msg.great_throw", Formatting.GOLD);
            } else if (outcome == Outcome.CRIT_FAIL) {
                held.decrementUnlessCreative(1, sp);
                Checks.say(sp, "d20mod.msg.slipped", Formatting.RED);
                sp.currentScreenHandler.syncState();
                return TypedActionResult.fail(held);
            }
            return TypedActionResult.pass(held);
        });
    }

    /** Вызывается миксином, когда еда доедена: начать и бросить ради перекида нельзя. */
    public static void onEaten(ServerPlayerEntity sp) {
        if (checks == null || !checks.applies(sp, ActionType.EAT)) return;

        Outcome outcome = checks.roll(sp, ActionType.EAT).outcome();
        if (outcome == Outcome.CRIT_SUCCESS) {
            sp.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 1));
            Checks.say(sp, "d20mod.msg.tasty", Formatting.GOLD);
        } else if (outcome == Outcome.CRIT_FAIL) {
            sp.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 200, 0));
            Checks.say(sp, "d20mod.msg.bad_food", Formatting.RED);
        }
        checks.extremeEvent(sp, ActionType.EAT, outcome, sp.getBlockPos(), null);
    }
}
