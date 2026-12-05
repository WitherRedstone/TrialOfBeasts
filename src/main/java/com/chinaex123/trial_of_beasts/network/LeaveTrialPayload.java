package com.chinaex123.trial_of_beasts.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record LeaveTrialPayload() implements CustomPacketPayload {
    public static final Type<LeaveTrialPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("trial_of_beasts", "leave_trial"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LeaveTrialPayload> STREAM_CODEC =
            StreamCodec.unit(new LeaveTrialPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
