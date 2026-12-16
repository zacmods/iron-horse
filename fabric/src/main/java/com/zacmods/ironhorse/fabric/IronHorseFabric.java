package com.zacmods.ironhorse.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import com.zacmods.ironhorse.IronHorse;
import com.zacmods.ironhorse.network.DriverInputPayload;
import com.zacmods.ironhorse.network.ModNetworking;

/** Starts Iron Horse on Fabric and connects Fabric's events to the shared code. */
public class IronHorseFabric implements ModInitializer {
	@Override
	public void onInitialize() {
		IronHorse.init();

		PayloadTypeRegistry.serverboundPlay().register(DriverInputPayload.TYPE, DriverInputPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(DriverInputPayload.TYPE,
				(payload, context) -> ModNetworking.handleDriverInput(context.player(), payload));

		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> IronHorse.onUseEntity(player, level, hand, entity));
		UseBlockCallback.EVENT.register(IronHorse::onUseBlock);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> IronHorse.onPlayerJoin(handler.player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> IronHorse.onPlayerLeave(handler.player));
		ServerEntityEvents.ENTITY_UNLOAD.register(IronHorse::onEntityUnload);
		ServerLevelEvents.LOAD.register((server, level) -> IronHorse.onLevelLoad(level));
		ServerTickEvents.END_SERVER_TICK.register(IronHorse::onServerTickEnd);
	}
}
