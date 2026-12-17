package com.zacmods.ironhorse.neoforge;

import net.minecraft.client.Minecraft;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;

import com.zacmods.ironhorse.IronHorse;
import com.zacmods.ironhorse.client.IronHorseClient;

/** Starts the client side of Iron Horse on NeoForge. */
@Mod(value = IronHorse.MOD_ID, dist = Dist.CLIENT)
public final class IronHorseNeoForgeClient {
	public IronHorseNeoForgeClient(IEventBus modBus) {
		modBus.addListener(EntityRenderersEvent.RegisterRenderers.class,
				event -> IronHorseClient.registerRenderers(event::registerEntityRenderer));
		IronHorseClient.init();
		NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> IronHorseClient.onClientTick(Minecraft.getInstance()));
	}
}
