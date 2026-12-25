package com.zacmods.ironhorse.forge;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;

import com.zacmods.ironhorse.IronHorse;
import com.zacmods.ironhorse.network.DriverInputPayload;
import com.zacmods.ironhorse.network.ModNetworking;

/** Iron Horse's network channel on Forge. */
final class ForgeNetwork {
	/** Optional, so a player with Iron Horse can still join a server without it. */
	static final Channel<CustomPacketPayload> CHANNEL = ChannelBuilder.named(IronHorse.id("main"))
			.networkProtocolVersion(1)
			.optional()
			.payloadChannel()
				.play()
					.serverbound()
						.addMain(DriverInputPayload.TYPE, DriverInputPayload.CODEC, (payload, context) -> {
							ServerPlayer player = context.getSender();
							if (player != null) {
								ModNetworking.handleDriverInput(player, payload);
							}
						})
			.build();

	private ForgeNetwork() {
	}

	/** Creates the channel. Must run while the mod is being constructed. */
	static void init() {
	}
}
