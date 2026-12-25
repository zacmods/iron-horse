package com.zacmods.ironhorse.forge;

import net.minecraft.client.Minecraft;

import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;

import com.zacmods.ironhorse.client.IronHorseClient;

/** Starts the client side of Iron Horse on Forge. Only loaded on the client. */
final class IronHorseForgeClient {
	private IronHorseForgeClient() {
	}

	static void init(BusGroup modBus) {
		EntityRenderersEvent.RegisterRenderers.getBus(modBus).addListener(
				event -> IronHorseClient.registerRenderers(event::registerEntityRenderer));
		IronHorseClient.init();
		TickEvent.ClientTickEvent.Post.BUS.addListener(event -> IronHorseClient.onClientTick(Minecraft.getInstance()));
	}
}
