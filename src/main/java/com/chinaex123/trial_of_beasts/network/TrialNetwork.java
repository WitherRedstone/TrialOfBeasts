package com.chinaex123.trial_of_beasts.network;

import com.chinaex123.trial_of_beasts.TrialofBeasts;
import com.chinaex123.trial_of_beasts.client.ClientNetwork;
import com.chinaex123.trial_of_beasts.server.TrialManager;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class TrialNetwork {
    private TrialNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(StartTrialPayload.TYPE, StartTrialPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        TrialManager.start(player, payload.offerId(), payload.optionId());
                    }
                }));
        registrar.playToServer(RerollTrialPayload.TYPE, RerollTrialPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        TrialManager.reroll(player, payload.offerId());
                    }
                }));
        registrar.playToServer(LeaveTrialPayload.TYPE, LeaveTrialPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        TrialManager.leave(player);
                    }
                }));

        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientNetwork.register(registrar);
        } else {
            TrialofBeasts.LOGGER.debug("Skipping trial client payload handlers on dedicated server");
        }
    }
}
