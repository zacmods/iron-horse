package com.zacmods.ironhorse.fabric;


import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

import com.zacmods.ironhorse.client.IronHorseClient;

/** Starts the client side of Iron Horse on Fabric. */
public class IronHorseFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		IronHorseClient.registerRenderers(EntityRendererRegistry::register);
		IronHorseClient.init();
		ClientTickEvents.END_CLIENT_TICK.register(IronHorseClient::onClientTick);
	}
}
