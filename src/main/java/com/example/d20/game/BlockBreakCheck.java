package com.example.d20.game;

import com.example.d20.core.ActionType;
import com.example.d20.core.Outcome;
import com.example.d20.core.OutcomeResolver;
import com.example.d20.core.RollResult;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

/** Ломание блоков: добыча, рубка, копка, урожай. */
public final class BlockBreakCheck {

    private BlockBreakCheck() {}

    public static void register(Checks checks) {
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, be) -> {
            if (!(world instanceof ServerWorld sw) || !(player instanceof ServerPlayerEntity sp)) return true;
            // Трава, цветы, факелы ломаются мгновенно и проверки не стоят; урожай проверяем
            if (state.getHardness(sw, pos) == 0 && !(state.getBlock() instanceof CropBlock)) return true;

            ActionType action = classify(state);
            if (!checks.applies(sp, action)) return true;

            int dc = checks.config().dc(action);
            if (state.isIn(BlockTags.DIAMOND_ORES) || state.isIn(BlockTags.EMERALD_ORES)) dc += 3;
            if (state.getHardness(sw, pos) >= 30) dc += 5; // обсидиан, древние обломки
            RollResult roll = checks.roll(sp, action, dc, sp.getMainHandStack(), state, null);
            Outcome outcome = roll.outcome();
            boolean proceed = true;
            switch (outcome) {
                case CRIT_SUCCESS -> reward(sw, sp, pos, state, be, OutcomeResolver.extraCopies(roll));
                case CRIT_FAIL -> proceed = punish(sw, sp, pos, be);
                case FAIL -> {
                    sp.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 100, 0));
                    // Инструмент дополнительно изнашивается
                    sp.getMainHandStack().damage(2, sp, EquipmentSlot.MAINHAND);
                    Checks.say(sp, "d20mod.msg.tool_worn", Formatting.YELLOW);
                }
                case GREAT_SUCCESS -> {
                    sp.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 100, 0));
                    Checks.say(sp, "d20mod.msg.inspiration", Formatting.GREEN);
                }
                case NEUTRAL, SUCCESS -> {}
            }
            checks.extremeEvent(sp, action, outcome, pos, state);
            return proceed;
        });
    }

    static ActionType classify(BlockState state) {
        if (state.isIn(ConventionalBlockTags.ORES)) return ActionType.MINE_ORE;
        if (state.isIn(BlockTags.LOGS)) return ActionType.CHOP_WOOD;
        if (state.isIn(BlockTags.CROPS)) return ActionType.HARVEST;
        if (state.isIn(BlockTags.LEAVES)) return ActionType.LEAVES;
        if (state.isIn(BlockTags.PICKAXE_MINEABLE)) return ActionType.MINE_STONE;
        if (state.isIn(BlockTags.SHOVEL_MINEABLE)) return ActionType.DIG;
        return ActionType.BREAK_OTHER;
    }

    private static void reward(ServerWorld sw, ServerPlayerEntity sp, BlockPos pos, BlockState state, BlockEntity be, int copies) {
        // Удваиваем только то, что нельзя поставить обратно и сломать снова:
        // добычу из руды (кроме самого блока руды) и созревший урожай
        boolean ore = state.isIn(ConventionalBlockTags.ORES);
        boolean ripe = state.getBlock() instanceof CropBlock crop && crop.isMature(state);
        boolean doubled = false;
        if ((ore || ripe) && be == null && !sp.isCreative() && sp.canHarvest(state)) {
            for (ItemStack s : Block.getDroppedStacks(state, sw, pos, null, sp, sp.getMainHandStack())) {
                if (ore && s.isOf(state.getBlock().asItem())) continue;
                for (int i = 0; i < copies; i++) Block.dropStack(sw, pos, s.copy());
                doubled = true;
            }
        }
        if (doubled) {
            Checks.say(sp, copies > 1 ? "d20mod.msg.drop_triple" : "d20mod.msg.drop_double", Formatting.GOLD);
        } else {
            sp.addExperience(5);
            Checks.say(sp, "d20mod.msg.xp", Formatting.GOLD);
        }
    }

    /** Возвращает false, если обычное ломание надо отменить. */
    private static boolean punish(ServerWorld sw, ServerPlayerEntity sp, BlockPos pos, BlockEntity be) {
        sp.damage(sw.getDamageSources().generic(), 2.0f);
        // Сундуки и шалкеры не уничтожаем, чтобы не пропали вещи
        if (be != null) {
            Checks.say(sp, "d20mod.msg.hit", Formatting.RED);
            return true;
        }
        sw.breakBlock(pos, false, sp);
        Checks.say(sp, "d20mod.msg.dust", Formatting.RED);
        return false;
    }
}
