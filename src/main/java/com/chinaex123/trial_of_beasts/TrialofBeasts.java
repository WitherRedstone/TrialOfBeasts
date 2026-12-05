package com.chinaex123.trial_of_beasts;

import com.chinaex123.trial_of_beasts.command.TrialCommands;
import com.chinaex123.trial_of_beasts.config.TOBServerConfig;
import com.chinaex123.trial_of_beasts.data.TrialReloadListener;
import com.chinaex123.trial_of_beasts.item.ModItems;
import com.chinaex123.trial_of_beasts.network.TrialNetwork;
import com.chinaex123.trial_of_beasts.server.TrialEvents;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.slf4j.Logger;

@Mod(TrialofBeasts.MODID)
public class TrialofBeasts {
    public static final String MODID = "trial_of_beasts";
    public static final Logger LOGGER = LogUtils.getLogger();

    public TrialofBeasts(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, TOBServerConfig.SPEC);

        ModItems.register(modEventBus);
        TrialEvents.registerGameEvents();
        NeoForge.EVENT_BUS.addListener(TrialCommands::register);
        NeoForge.EVENT_BUS.addListener(this::onAddReloadListener);
        modEventBus.addListener(TrialNetwork::register);
    }

    private void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(new TrialReloadListener(event.getRegistryAccess()));
    }
}
