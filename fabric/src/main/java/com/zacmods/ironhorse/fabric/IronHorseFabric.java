package com.zacmods.ironhorse.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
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

		// The message is read on the network thread, then handled on the server thread.
		ServerPlayNetworking.registerGlobalReceiver(DriverInputPayload.ID, (server, player, handler, buf, sender) -> {
			DriverInputPayload payload = DriverInputPayload.read(buf);
			server.execute(() -> ModNetworking.handleDriverInput(player, payload));
		});

		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> IronHorse.onUseEntity(player, level, hand, entity));
		UseBlockCallback.EVENT.register(IronHorse::onUseBlock);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> IronHorse.onPlayerJoin(handler.player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> IronHorse.onPlayerLeave(handler.player));
		ServerEntityEvents.ENTITY_UNLOAD.register(IronHorse::onEntityUnload);
		ServerWorldEvents.LOAD.register((server, level) -> IronHorse.onLevelLoad(level));
		ServerTickEvents.END_SERVER_TICK.register(IronHorse::onServerTickEnd);
	}
}
