package com.example.d20.game;

import com.example.d20.core.ActionType;
import com.example.d20.core.Outcome;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Formatting;

/** Крафт вещей с прочностью. Блоки и материалы не проверяются: удвоение дало бы дюп. */
public final class CraftCheck {

    private static Checks checks;

    private CraftCheck() {}

    public static void register(Checks instance) {
        checks = instance;
    }

    public static void onCrafted(ItemStack stack, ServerPlayerEntity sp) {
        if (checks == null || stack.isEmpty() || !stack.isDamageable() || stack.getDamage() != 0) return;
        if (!(sp.currentScreenHandler instanceof CraftingScreenHandler
            || sp.currentScreenHandler instanceof PlayerScreenHandler)) return;
        // С полным инвентарём shift-клик вызывает нас без крафта: можно было бы перебрасывать бесконечно
        if (sp.getInventory().getEmptySlot() == -1) return;
        if (!checks.applies(sp, ActionType.CRAFT)) return;

        Outcome outcome = checks.roll(sp, ActionType.CRAFT).outcome();
        if (outcome == Outcome.CRIT_SUCCESS) {
            sp.addExperience(3);
            Checks.say(sp, "d20mod.msg.fine_work", Formatting.GOLD);
        } else if (outcome == Outcome.CRIT_FAIL) {
            stack.setDamage(stack.getMaxDamage() / 4);
            Checks.say(sp, "d20mod.msg.flawed", Formatting.RED);
        }
        checks.extremeEvent(sp, ActionType.CRAFT, outcome, sp.getBlockPos(), null);
    }
}
