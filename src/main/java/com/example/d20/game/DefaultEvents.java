package com.example.d20.game;

import com.example.d20.Msg;
import com.example.d20.core.ActionType;
import com.example.d20.core.EventCategory;
import com.example.d20.core.EventDef;
import com.example.d20.core.Outcome;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Difficulty;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static com.example.d20.core.EventCategory.*;

/** Стандартный набор событий. */
public final class DefaultEvents {

    private DefaultEvents() {}

    public static EventRegistry create() {
        EventRegistry r = new EventRegistry();
        fails(r);
        successes(r);
        return r;
    }

    private static void fails(EventRegistry r) {
        bad(r, "silverfish_nest", "d20mod.event.silverfish_nest", MINING, 3, 60,
            c -> c.action().isMining() && hostileAllowed(c) && underground(c),
            c -> {
                for (int i = 0; i < 3; i++) EntityType.SILVERFISH.spawn(world(c), c.pos(), SpawnReason.EVENT);
            });
        bad(r, "monster_ambush", "d20mod.event.monster_ambush", EXTREME, 1, 300,
            c -> !c.action().opensMenu() && hostileAllowed(c) && (underground(c) || world(c).isNight()),
            c -> {
                spawnNear(c, EntityType.ZOMBIE, 2);
                spawnNear(c, EntityType.SKELETON, 1);
            });
        bad(r, "weakness_curse", "d20mod.event.weakness_curse", COMBAT, 2, 0,
            c -> c.action() == ActionType.ATTACK,
            c -> c.player().addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 200, 0)));
        bad(r, "lost_items", "d20mod.event.lost_items", SURVIVAL, 2, 120,
            c -> !stacks(c.player()).isEmpty(),
            c -> {
                ServerPlayerEntity p = c.player();
                List<ItemStack> list = stacks(p);
                ItemStack stack = list.get(p.getRandom().nextInt(list.size()));
                // Не уничтожаем: часть стопки падает рядом, её можно подобрать
                p.dropItem(stack.split(Math.max(1, stack.getCount() / 4)), true, true);
            });
        bad(r, "gear_damage", "d20mod.event.gear_damage", SURVIVAL, 2, 60,
            c -> !gear(c.player()).isEmpty(),
            c -> {
                List<ItemStack> list = gear(c.player());
                ItemStack stack = list.get(c.player().getRandom().nextInt(list.size()));
                // Десятая часть прочности, но вещь не ломается
                int damage = stack.getDamage() + stack.getMaxDamage() / 10;
                stack.setDamage(Math.min(damage, stack.getMaxDamage() - 1));
            });
        bad(r, "thunder_omen", "d20mod.event.thunder_omen", WORLD, 1, 300,
            c -> world(c).isSkyVisible(c.player().getBlockPos()),
            c -> {
                LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world(c));
                if (bolt != null) {
                    bolt.setCosmetic(true); // без пожара и урона
                    bolt.setPosition(c.player().getX() + 3, c.player().getY(), c.player().getZ() + 3);
                    world(c).spawnEntity(bolt);
                }
                c.player().addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 100, 0));
            });
        bad(r, "bat_swarm", "d20mod.event.bat_swarm", WORLD, 2, 120,
            DefaultEvents::underground,
            c -> spawnNear(c, EntityType.BAT, 6));
        bad(r, "hunger_curse", "d20mod.event.hunger_curse", SURVIVAL, 2, 60,
            c -> c.action() != ActionType.EAT,
            c -> c.player().addStatusEffect(new StatusEffectInstance(StatusEffects.HUNGER, 300, 1)));
        bad(r, "bad_reputation", "d20mod.event.bad_reputation", TRADE, 2, 600,
            c -> c.action() == ActionType.TRADE,
            c -> c.player().addStatusEffect(new StatusEffectInstance(StatusEffects.UNLUCK, 6000, 0)));
        bad(r, "workshop_sparks", "d20mod.event.workshop_sparks", CRAFT, 3, 0,
            c -> c.action() == ActionType.CRAFT,
            c -> c.player().damage(world(c).getDamageSources().generic(), 2.0f));
        bad(r, "spoiled_food", "d20mod.event.spoiled_food", SURVIVAL, 2, 60,
            c -> c.action() == ActionType.EAT,
            c -> c.player().addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 100, 0)));
    }

    private static void successes(EventRegistry r) {
        good(r, "battle_blessing", "d20mod.event.battle_blessing", COMBAT, 2, 0,
            c -> c.action() == ActionType.ATTACK,
            c -> c.player().addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 200, 0)));
        good(r, "second_wind", "d20mod.event.second_wind", COMBAT, 2, 60,
            c -> c.action() == ActionType.ATTACK,
            c -> c.player().heal(6.0f));
        good(r, "fortune_blessing", "d20mod.event.fortune_blessing", SURVIVAL, 1, 600,
            c -> true,
            c -> c.player().addStatusEffect(new StatusEffectInstance(StatusEffects.LUCK, 1200, 0)));
        good(r, "monster_sense", "d20mod.event.monster_sense", WORLD, 1, 120,
            c -> !hostiles(c).isEmpty(),
            c -> hostiles(c).forEach(m ->
                m.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 200, 0))));
        good(r, "rich_vein", "d20mod.event.rich_vein", MINING, 1, 600,
            c -> baseStone(c) && underground(c),
            c -> drop(c, new ItemStack(Items.RAW_IRON, 1 + c.player().getRandom().nextInt(2))));
        good(r, "master_inspiration", "d20mod.event.master_inspiration", CRAFT, 2, 300,
            c -> c.action() == ActionType.CRAFT,
            c -> c.player().addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 1200, 0)));
        good(r, "hearty_meal", "d20mod.event.hearty_meal", SURVIVAL, 2, 300,
            c -> c.action() == ActionType.EAT,
            c -> c.player().addStatusEffect(new StatusEffectInstance(StatusEffects.SATURATION, 20, 0)));
        good(r, "merchant_gift", "d20mod.event.merchant_gift", TRADE, 2, 1200,
            c -> c.action() == ActionType.TRADE,
            c -> c.player().giveItemStack(new ItemStack(Items.EMERALD, 1 + c.player().getRandom().nextInt(2))));

        // Редкие награды: крошечный шанс и долгая пауза, чтобы не ломать экономику
        good(r, "hidden_diamond", "d20mod.event.hidden_diamond", RARE, 0.02, 1200,
            c -> baseStone(c) && underground(c) && c.pos().getY() < 48,
            c -> drop(c, new ItemStack(Items.DIAMOND)));
        good(r, "buried_relic", "d20mod.event.buried_relic", RARE, 0.02, 1200,
            c -> c.action() == ActionType.DIG,
            c -> drop(c, new ItemStack(c.player().getRandom().nextBoolean() ? Items.EMERALD : Items.GOLDEN_APPLE)));
    }

    private static void bad(EventRegistry r, String id, String title, EventCategory category, double chance,
                            int cooldown, Predicate<EventRegistry.Context> when, Consumer<EventRegistry.Context> what) {
        add(r, new EventDef(id, title, title, category, Outcome.CRIT_FAIL, chance, cooldown),
            Formatting.DARK_RED, when, what);
    }

    private static void good(EventRegistry r, String id, String title, EventCategory category, double chance,
                             int cooldown, Predicate<EventRegistry.Context> when, Consumer<EventRegistry.Context> what) {
        add(r, new EventDef(id, title, title, category, Outcome.CRIT_SUCCESS, chance, cooldown),
            Formatting.LIGHT_PURPLE, when, what);
    }

    private static void add(EventRegistry r, EventDef def, Formatting color,
                            Predicate<EventRegistry.Context> when, Consumer<EventRegistry.Context> what) {
        r.register(def, when, c -> {
            what.accept(c);
            String text = def.title();
            // Открытое меню закрывает панель, поэтому пишем в чат
            if (c.action().opensMenu()) c.player().sendMessage(Msg.text(text).formatted(color), false);
            else Checks.say(c.player(), text, color);
        });
    }

    private static ServerWorld world(EventRegistry.Context c) {
        return c.player().getServerWorld();
    }

    private static boolean hostileAllowed(EventRegistry.Context c) {
        return world(c).getDifficulty() != Difficulty.PEACEFUL;
    }

    private static boolean underground(EventRegistry.Context c) {
        return !world(c).isSkyVisible(c.player().getBlockPos());
    }

    private static boolean baseStone(EventRegistry.Context c) {
        return c.action() == ActionType.MINE_STONE && c.state() != null
            && c.state().isIn(BlockTags.BASE_STONE_OVERWORLD);
    }

    private static void drop(EventRegistry.Context c, ItemStack stack) {
        net.minecraft.block.Block.dropStack(world(c), c.pos(), stack);
    }

    /** Ставит существ в свободные места неподалёку; если мест нет, никого. */
    private static void spawnNear(EventRegistry.Context c, EntityType<?> type, int count) {
        var random = c.player().getRandom();
        BlockPos center = c.player().getBlockPos();
        int spawned = 0;
        for (int attempt = 0; attempt < 40 && spawned < count; attempt++) {
            BlockPos p = center.add(random.nextInt(11) - 5, random.nextInt(3) - 1, random.nextInt(11) - 5);
            if (p.getSquaredDistance(center) < 9) continue;
            ServerWorld w = world(c);
            if (w.getBlockState(p).isAir() && w.getBlockState(p.up()).isAir() && !w.getBlockState(p.down()).isAir()) {
                type.spawn(w, p, SpawnReason.EVENT);
                spawned++;
            }
        }
    }

    private static List<HostileEntity> hostiles(EventRegistry.Context c) {
        return world(c).getEntitiesByClass(HostileEntity.class, c.player().getBoundingBox().expand(24), m -> m.isAlive());
    }

    /** Складываемые предметы из инвентаря: инструменты и шалкеры сюда не попадают. */
    private static List<ItemStack> stacks(ServerPlayerEntity p) {
        List<ItemStack> list = new ArrayList<>();
        for (int i = 0; i < p.getInventory().size(); i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (!s.isEmpty() && s.getMaxCount() > 1) list.add(s);
        }
        return list;
    }

    private static List<ItemStack> gear(ServerPlayerEntity p) {
        List<ItemStack> list = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack s = p.getEquippedStack(slot);
            if (!s.isEmpty() && s.isDamageable()) list.add(s);
        }
        return list;
    }
}
