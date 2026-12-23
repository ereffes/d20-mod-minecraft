package com.example.d20.game;

import com.example.d20.Msg;
import com.example.d20.core.ActionType;
import com.example.d20.core.Outcome;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.passive.WanderingTraderEntity;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.village.TradeOffer;

import java.util.HashSet;
import java.util.Set;

/** Торг с жителем или бродячим торговцем: бросок меняет цены на время окна торговли. */
public final class TradeCheck {

    private static Checks checks;
    private static final Set<WanderingTraderEntity> discounted = new HashSet<>();

    private TradeCheck() {}

    public static void register(Checks instance) {
        checks = instance;
        // У бродячего торговца нет пересчёта цен, поэтому меняем их до открытия окна
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (player instanceof ServerPlayerEntity sp && entity instanceof WanderingTraderEntity trader
                && trader.isAlive() && !trader.hasCustomer() && !discounted.contains(trader)
                && !(sp.getStackInHand(hand).getItem() instanceof SpawnEggItem)
                && !trader.getOffers().isEmpty()) {
                trader.getOffers().forEach(TradeOffer::clearSpecialPrice);
                discounted.add(trader);
                bargain(trader, sp);
            }
            return ActionResult.PASS;
        });
        // И сами возвращаем цены, когда окно закрыто
        ServerTickEvents.END_SERVER_TICK.register(server -> discounted.removeIf(trader -> {
            if (trader.isAlive() && trader.hasCustomer()) return false;
            trader.getOffers().forEach(TradeOffer::clearSpecialPrice);
            return true;
        }));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> discounted.clear());
    }

    /** Для жителя вызывается миксином после того, как он посчитал свои скидки. */
    public static void bargain(MerchantEntity villager, ServerPlayerEntity sp) {
        if (checks == null || !checks.applies(sp, ActionType.TRADE)) return;

        // Кость зависит от мира, жителя, игрока и игрового дня: переоткрытие окна её не меняет
        long day = sp.getServerWorld().getTimeOfDay() / 24000;
        long seed = sp.getServerWorld().getSeed()
            ^ villager.getUuid().getMostSignificantBits() * 31 ^ villager.getUuid().getLeastSignificantBits()
            ^ Long.rotateLeft(sp.getUuid().getLeastSignificantBits(), 17) ^ sp.getUuid().getMostSignificantBits()
            ^ day * 0x9E3779B97F4A7C15L;
        Outcome outcome = checks.rollSeeded(sp, ActionType.TRADE, villager, seed).outcome();

        checks.extremeEvent(sp, ActionType.TRADE, outcome, sp.getBlockPos(), null);
        double factor = switch (outcome) {
            case CRIT_SUCCESS -> -0.3;
            case GREAT_SUCCESS -> -0.2;
            case SUCCESS -> -0.1;
            case NEUTRAL -> 0;
            case FAIL -> 0.15;
            case CRIT_FAIL -> 0.35;
        };
        if (factor == 0) return;
        // Ванильная игра сбрасывает specialPrice при закрытии окна
        for (TradeOffer offer : villager.getOffers()) {
            offer.increaseSpecialPrice((int) Math.round(offer.getOriginalFirstBuyItem().getCount() * factor));
        }
        // Окно торговли может закрывать панель, поэтому пишем прямо в чат
        sp.sendMessage(Msg.text(factor < 0 ? "d20mod.msg.trade_good" : "d20mod.msg.trade_bad")
            .formatted(factor < 0 ? Formatting.GREEN : Formatting.RED), false);
    }
}
