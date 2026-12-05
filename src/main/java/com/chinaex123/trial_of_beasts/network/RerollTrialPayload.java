package com.chinaex123.trial_of_beasts.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record RerollTrialPayload(String offerId) implements CustomPacketPayload {
    public static final Type<RerollTrialPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("trial_of_beasts", "reroll_trial"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RerollTrialPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, RerollTrialPayload::offerId, RerollTrialPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
