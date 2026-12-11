package com.zacmods.ironhorse.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import com.zacmods.ironhorse.entity.LocomotiveEntity;

public final class ModNetworking {
	private ModNetworking() {
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(DriverInputPayload.TYPE, DriverInputPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(DriverInputPayload.TYPE, (payload, context) -> {
			if (context.player().getVehicle() instanceof LocomotiveEntity engine) {
				engine.setDriverInput(payload.forward(), payload.back(), payload.whistle());
			}
		});
	}
}
