package com.zacmods.ironhorse.neoforge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;

import com.zacmods.ironhorse.IronHorse;
import com.zacmods.ironhorse.client.IronHorseClient;

/** Starts the client side of Iron Horse on NeoForge. */
@Mod(value = IronHorse.MOD_ID, dist = Dist.CLIENT)
public final class IronHorseNeoForgeClient {
	public IronHorseNeoForgeClient(IEventBus modBus) {
		modBus.addListener(RegisterEvent.class, event -> {
			if (event.getRegistryKey().equals(BuiltInClientRegistries.ENTITY_RENDERER.key())) {
				IronHorseClient.registerRenderers();
			}
		});
		IronHorseClient.init();
		NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> IronHorseClient.onClientTick(Minecraft.getInstance()));
	}
}
