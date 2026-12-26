package com.zacmods.ironhorse.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import com.zacmods.ironhorse.IronHorse;

/**
 * Sent from the client to the server while a player drives an engine: which of the driving keys
 * are held. Each loader carries it on its own channel (see {@link com.zacmods.ironhorse.platform.Platform}).
 */
public record DriverInputPayload(boolean forward, boolean back, boolean whistle) {
	public static final ResourceLocation ID = IronHorse.id("driver_input");

	public void write(FriendlyByteBuf buf) {
		buf.writeBoolean(this.forward);
		buf.writeBoolean(this.back);
		buf.writeBoolean(this.whistle);
	}

	public static DriverInputPayload read(FriendlyByteBuf buf) {
		return new DriverInputPayload(buf.readBoolean(), buf.readBoolean(), buf.readBoolean());
	}
}
