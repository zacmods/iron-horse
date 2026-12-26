package com.zacmods.ironhorse.forge;

import net.minecraft.client.Minecraft;

import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

import com.zacmods.ironhorse.client.IronHorseClient;

/** Starts the client side of Iron Horse on Forge. Only loaded on the client. */
final class IronHorseForgeClient {
	private IronHorseForgeClient() {
	}

	static void init(IEventBus modBus) {
		modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
				IronHorseClient.registerRenderers(event::registerEntityRenderer));
		IronHorseClient.init();
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END) {
				IronHorseClient.onClientTick(Minecraft.getInstance());
			}
		});
	}
}
