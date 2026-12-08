package com.ironhorse.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import com.ironhorse.entity.LocomotiveEntity;
import com.ironhorse.network.DriverInputPayload;
import com.ironhorse.registry.ModEntities;

public class IronHorseClient implements ClientModInitializer {
	private boolean wasDriving;
	private boolean lastForward;
	private boolean lastBack;
	private boolean lastWhistle;

	@Override
	@SuppressWarnings({"rawtypes", "unchecked"})
	public void onInitializeClient() {
		// Every rail vehicle is drawn as a minecart carrying its body as a display block, the
		// same way vanilla draws the furnace minecart; RailVehicleRenderer keeps engines front-first.
		// The cast lets the stock minecart renderer (typed for AbstractMinecart) draw our subclasses.
		for (EntityType<?> vehicle : ModEntities.ALL_RAIL_VEHICLES) {
			EntityType<AbstractMinecart> type = (EntityType<AbstractMinecart>) vehicle;
			// Since 26.4 renderers live in a registry that refuses the same provider object twice. A method
			// reference like RailVehicleRenderer::new is one shared object, so each type gets its own provider.
			EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, type, new RailVehicleProvider(vehicle));
		}

		// Driving in first person, you see the cab view of your engine: no chimney or dome in your sightline.
		LocomotiveEntity.showCabView = engine -> {
			Minecraft client = Minecraft.getInstance();
			return client.player != null
					&& client.player.getVehicle() == engine
					&& client.options.getCameraType().isFirstPerson();
		};

		ClientTickEvents.END_CLIENT_TICK.register(this::sendDriverInput);
	}

	/** Forwards W / S / Space to the server while the player rides a locomotive. */
	private void sendDriverInput(Minecraft client) {
		boolean driving = client.player != null && client.player.getVehicle() instanceof LocomotiveEntity;
		if (!driving && !this.wasDriving) {
			return;
		}

		// Key mappings read as released while a menu is open, so no extra screen check is needed.
		boolean forward = driving && client.options.keyUp.isDown();
		boolean back = driving && client.options.keyDown.isDown();
		boolean whistle = driving && client.options.keyJump.isDown();

		boolean changed = forward != this.lastForward || back != this.lastBack || whistle != this.lastWhistle;
		if ((changed || driving != this.wasDriving) && ClientPlayNetworking.canSend(DriverInputPayload.TYPE)) {
			ClientPlayNetworking.send(new DriverInputPayload(forward, back, whistle));
		}

		this.lastForward = forward;
		this.lastBack = back;
		this.lastWhistle = whistle;
		this.wasDriving = driving;
	}

	/** Builds a {@link RailVehicleRenderer}; one per entity type (see onInitializeClient). */
	private record RailVehicleProvider(EntityType<?> type) implements EntityRendererProvider<AbstractMinecart> {
		@Override
		public EntityRenderer<AbstractMinecart, ?> create(EntityRendererProvider.Context context) {
			return new RailVehicleRenderer(context);
		}
	}
}
