package com.zacmods.ironhorse.network;

import net.minecraft.server.level.ServerPlayer;

import com.zacmods.ironhorse.entity.LocomotiveEntity;

/** What the server does with messages from the client. Each loader registers them its own way. */
public final class ModNetworking {
	private ModNetworking() {
	}

	/** The driver's keys changed: only counts if they are riding an engine. */
	public static void handleDriverInput(ServerPlayer player, DriverInputPayload payload) {
		if (player.getVehicle() instanceof LocomotiveEntity engine) {
			engine.setDriverInput(payload.forward(), payload.back(), payload.whistle());
		}
	}
}
