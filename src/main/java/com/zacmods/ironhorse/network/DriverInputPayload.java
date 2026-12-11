package com.zacmods.ironhorse.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.zacmods.ironhorse.IronHorse;

/** Sent by the client while riding a locomotive whenever the driver's keys change. */
public record DriverInputPayload(boolean forward, boolean back, boolean whistle) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<DriverInputPayload> TYPE =
			new CustomPacketPayload.Type<>(IronHorse.id("driver_input"));

	public static final StreamCodec<RegistryFriendlyByteBuf, DriverInputPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, DriverInputPayload::forward,
			ByteBufCodecs.BOOL, DriverInputPayload::back,
			ByteBufCodecs.BOOL, DriverInputPayload::whistle,
			DriverInputPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
