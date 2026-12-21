package com.zacmods.ironhorse.forge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.registries.RegisterEvent;

import com.zacmods.ironhorse.client.IronHorseClient;

/** Starts the client side of Iron Horse on Forge. Only loaded on the client. */
final class IronHorseForgeClient {
	private IronHorseForgeClient() {
	}

	static void init(BusGroup modBus) {
		RegisterEvent.getBus(modBus).addListener(event -> {
			if (event.getRegistryKey().equals(BuiltInClientRegistries.ENTITY_RENDERER.key())) {
				IronHorseClient.registerRenderers();
			}
		});
		IronHorseClient.init();
		TickEvent.ClientTickEvent.Post.BUS.addListener(event -> IronHorseClient.onClientTick(Minecraft.getInstance()));
	}
}
