package com.zacmods.ironhorse.fabric;

import net.minecraft.client.renderer.entity.EntityRenderers;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import com.zacmods.ironhorse.client.IronHorseClient;

/** Starts the client side of Iron Horse on Fabric. */
public class IronHorseFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		IronHorseClient.registerRenderers(EntityRenderers::register);
		IronHorseClient.init();
		ClientTickEvents.END_CLIENT_TICK.register(IronHorseClient::onClientTick);
	}
}
