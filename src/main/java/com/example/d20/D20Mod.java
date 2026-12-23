package com.example.d20;

import com.example.d20.core.ConfigurationManager;
import com.example.d20.game.*;
import com.example.d20.net.NotePayload;
import com.example.d20.net.RollPayload;
import com.example.d20.net.SettingRequestPayload;
import com.example.d20.net.SettingsPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Точка входа: только связывает части мода между собой. */
public class D20Mod implements ModInitializer {

    private static final Logger LOG = LoggerFactory.getLogger("d20mod");

    @Override
    public void onInitialize() {
        ConfigurationManager configs = new ConfigurationManager(
            FabricLoader.getInstance().getConfigDir().resolve("d20mod.json"));
        boolean loaded = configs.load();
        if (!loaded) LOG.warn("Could not read or create d20mod.json, using default settings");

        PayloadTypeRegistry.playS2C().register(RollPayload.ID, RollPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(NotePayload.ID, NotePayload.CODEC);

        PayloadTypeRegistry.playS2C().register(SettingsPayload.ID, SettingsPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SettingRequestPayload.ID, SettingRequestPayload.CODEC);
        SettingsServer.register(configs);

        EventRegistry events = DefaultEvents.create();
        if (events.fillDefaults(configs.get()) && loaded) configs.save();
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> events.reset());

        WorldFreezeManager freezer = new WorldFreezeManager();
        freezer.register(); // до проверок
        Checks checks = new Checks(configs, events, freezer);
        BlockBreakCheck.register(checks);
        UseBlockCheck.register(checks);
        AttackCheck.register(checks);
        RangedCheck.register(checks);
        ItemCheck.register(checks);
        TradeCheck.register(checks);
        CraftCheck.register(checks);
        D20Command.register(configs);

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> checks.forget(handler.player.getUuid()));
    }
}
