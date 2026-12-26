package com.zacmods.ironhorse.forge;

import net.minecraft.server.level.ServerPlayer;

import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import com.zacmods.ironhorse.IronHorse;
import com.zacmods.ironhorse.network.DriverInputPayload;
import com.zacmods.ironhorse.network.ModNetworking;

/** Iron Horse's network channel on Forge. */
final class ForgeNetwork {
	private static final String VERSION = "1";

	/** Optional both ways, so a player with Iron Horse can still join a server without it. */
	static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(IronHorse.id("main"),
			() -> VERSION, NetworkRegistry.acceptMissingOr(VERSION), NetworkRegistry.acceptMissingOr(VERSION));

	private ForgeNetwork() {
	}

	/** Registers the messages. Must run while the mod is being constructed. */
	static void init() {
		CHANNEL.messageBuilder(DriverInputPayload.class, 0, NetworkDirection.PLAY_TO_SERVER)
				.encoder(DriverInputPayload::write)
				.decoder(DriverInputPayload::read)
				.consumerMainThread((payload, context) -> {
					ServerPlayer player = context.get().getSender();
					if (player != null) {
						ModNetworking.handleDriverInput(player, payload);
					}
				})
				.add();
	}
}
