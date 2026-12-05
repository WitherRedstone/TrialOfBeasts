package com.chinaex123.trial_of_beasts.client;

import com.chinaex123.trial_of_beasts.network.OpenLedgerPayload;
import com.chinaex123.trial_of_beasts.network.OpenTrialPayload;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ClientNetwork {
    private ClientNetwork() {
    }

    public static void register(PayloadRegistrar registrar) {
        registrar.playToClient(OpenTrialPayload.TYPE, OpenTrialPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> openTrial(payload.json())));
        registrar.playToClient(OpenLedgerPayload.TYPE, OpenLedgerPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> openLedger(payload.json())));
    }

    private static void openTrial(String json) {
        Minecraft.getInstance().setScreen(new TrialSelectScreen(json));
    }

    private static void openLedger(String json) {
        Minecraft.getInstance().setScreen(new TrialLedgerScreen(json));
    }
}
