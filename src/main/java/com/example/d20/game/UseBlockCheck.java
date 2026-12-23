package com.example.d20.game;

import com.example.d20.core.ActionType;
import com.example.d20.core.Outcome;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.inventory.LootableInventory;
import net.minecraft.item.BoneMealItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Грядки, посадка, удобрение, сундуки. */
public final class UseBlockCheck {

    private UseBlockCheck() {}

    public static void register(Checks checks) {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (!(world instanceof ServerWorld sw) || !(player instanceof ServerPlayerEntity sp)) return ActionResult.PASS;

            ItemStack held = sp.getStackInHand(hand);
            BlockPos pos = hit.getBlockPos();
            BlockState state = sw.getBlockState(pos);
            // Присев с предметом в руках, игрок использует предмет, а не блок
            boolean bypassesBlock = sp.shouldCancelInteraction()
                && !(sp.getMainHandStack().isEmpty() && sp.getOffHandStack().isEmpty());

            ActionType action;
            if (held.isIn(ItemTags.HOES) && hit.getSide() != Direction.DOWN && sw.isAir(pos.up())
                && (state.isOf(Blocks.GRASS_BLOCK) || state.isOf(Blocks.DIRT) || state.isOf(Blocks.DIRT_PATH))) {
                action = ActionType.TILL;
            } else if ((held.isOf(Items.WHEAT_SEEDS) || held.isOf(Items.CARROT)
                || held.isOf(Items.POTATO) || held.isOf(Items.BEETROOT_SEEDS))
                && state.isOf(Blocks.FARMLAND) && hit.getSide() == Direction.UP && sw.isAir(pos.up())) {
                action = ActionType.PLANT;
            } else if (held.isOf(Items.BONE_MEAL) && state.getBlock() instanceof Fertilizable f
                && f.isFertilizable(sw, pos, state)) {
                action = ActionType.BONE_MEAL;
            } else if (state.getBlock() instanceof ChestBlock && !bypassesBlock
                && !ChestBlock.isChestBlocked(sw, pos)) {
                action = ActionType.OPEN_CHEST;
            } else {
                return ActionResult.PASS;
            }
            if (!checks.applies(sp, action)) return ActionResult.PASS;

            Outcome outcome = checks.roll(sp, action, checks.config().dc(action), held, state, null).outcome();
            ActionResult result = ActionResult.PASS;
            if (outcome == Outcome.CRIT_SUCCESS) {
                switch (action) {
                    case OPEN_CHEST -> {
                        // Заначка только в нетронутых сундуках из мира: свои переставлять бесполезно
                        BlockEntity be = sw.getBlockEntity(pos);
                        if (be instanceof LootableInventory loot && loot.getLootTable() != null) {
                            sp.giveItemStack(new ItemStack(Items.GOLD_NUGGET, 3));
                            Checks.say(sp, "d20mod.msg.stash", Formatting.GOLD);
                        }
                    }
                    case PLANT -> {
                        sp.giveItemStack(held.copyWithCount(1));
                        Checks.say(sp, "d20mod.msg.seed_back", Formatting.GOLD);
                    }
                    case BONE_MEAL -> {
                        BoneMealItem.useOnFertilizable(new ItemStack(Items.BONE_MEAL), sw, pos);
                        sw.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                            pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 15, 0.3, 0.3, 0.3, 0.0);
                        Checks.say(sp, "d20mod.msg.double_meal", Formatting.GOLD);
                    }
                    default -> {
                        sp.giveItemStack(new ItemStack(Items.WHEAT_SEEDS, 4));
                        Checks.say(sp, "d20mod.msg.seeds_found", Formatting.GOLD);
                    }
                }
            } else if (outcome == Outcome.CRIT_FAIL) {
                switch (action) {
                    case OPEN_CHEST -> {
                        sp.damage(sw.getDamageSources().generic(), 3.0f);
                        Checks.say(sp, "d20mod.msg.mouse", Formatting.RED);
                    }
                    case TILL -> {
                        held.damage(20, sp, LivingEntity.getSlotForHand(hand));
                        Checks.say(sp, "d20mod.msg.hoe_crack", Formatting.RED);
                        result = ActionResult.FAIL;
                    }
                    default -> {
                        held.decrementUnlessCreative(1, sp);
                        Checks.say(sp, action == ActionType.PLANT ? "d20mod.msg.seeds_lost"
                            : "d20mod.msg.meal_lost", Formatting.RED);
                        result = ActionResult.FAIL;
                    }
                }
            }
            checks.extremeEvent(sp, action, outcome, pos, state);
            // Клиент уже «применил» предмет, возвращаем ему настоящий инвентарь
            if (result == ActionResult.FAIL) sp.currentScreenHandler.syncState();
            return result;
        });
    }
}
