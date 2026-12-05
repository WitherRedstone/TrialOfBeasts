package com.chinaex123.trial_of_beasts.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record StartTrialPayload(String offerId, String optionId) implements CustomPacketPayload {
    public static final Type<StartTrialPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("trial_of_beasts", "start_trial"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StartTrialPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, StartTrialPayload::offerId,
                    ByteBufCodecs.STRING_UTF8, StartTrialPayload::optionId,
                    StartTrialPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
