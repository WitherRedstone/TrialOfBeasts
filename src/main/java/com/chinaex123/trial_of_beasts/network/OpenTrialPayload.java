package com.chinaex123.trial_of_beasts.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record OpenTrialPayload(String json) implements CustomPacketPayload {
    public static final Type<OpenTrialPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("trial_of_beasts", "open_trial"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenTrialPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, OpenTrialPayload::json, OpenTrialPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
