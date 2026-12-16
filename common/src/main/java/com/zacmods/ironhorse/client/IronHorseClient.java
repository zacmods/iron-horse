package com.zacmods.ironhorse.client;

import java.util.Objects;

import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;

import com.zacmods.ironhorse.entity.LocomotiveEntity;
import com.zacmods.ironhorse.network.DriverInputPayload;
import com.zacmods.ironhorse.platform.Platform;
import com.zacmods.ironhorse.registry.ModEntities;

/**
 * The client side of Iron Horse, shared by Fabric and NeoForge. Each loader calls
 * {@link #registerRenderers()} while client registries are open, {@link #init()} once at
 * start-up, and {@link #onClientTick(Minecraft)} at the end of every client tick.
 */
public final class IronHorseClient {
	private static boolean wasDriving;
	private static boolean lastForward;
	private static boolean lastBack;
	private static boolean lastWhistle;

	private IronHorseClient() {
	}

	@SuppressWarnings({"rawtypes", "unchecked"})
	public static void registerRenderers() {
		// Every rail vehicle is drawn as a minecart carrying its body as a display block, the
		// same way vanilla draws the furnace minecart; RailVehicleRenderer keeps engines front-first.
		// The cast lets the stock minecart renderer (typed for AbstractMinecart) draw our subclasses.
		for (EntityType<?> vehicle : ModEntities.ALL_RAIL_VEHICLES) {
			EntityType<AbstractMinecart> type = (EntityType<AbstractMinecart>) vehicle;
			// Since 26.4 renderers live in a client registry that refuses the same provider object
			// twice. A method reference is one shared object, so this lambda captures the vehicle
			// type to make a separate provider for each type.
			EntityType<?> owner = vehicle;
			EntityRendererProvider<AbstractMinecart> provider = context -> {
				Objects.requireNonNull(owner);
				return new RailVehicleRenderer(context);
			};
			// The same as vanilla's (private) EntityRenderers.register: file it under the vehicle's id.
			Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), provider);
		}
	}

	public static void init() {
		// Driving in first person, you see the cab view of your engine: no chimney or dome in your sightline.
		LocomotiveEntity.showCabView = engine -> {
			Minecraft client = Minecraft.getInstance();
			return client.player != null
					&& client.player.getVehicle() == engine
					&& client.options.getCameraType().isFirstPerson();
		};
	}

	/** Forwards W / S / Space to the server while the player rides a locomotive. */
	public static void onClientTick(Minecraft client) {
		boolean driving = client.player != null && client.player.getVehicle() instanceof LocomotiveEntity;
		if (!driving && !wasDriving) {
			return;
		}

		// Key mappings read as released while a menu is open, so no extra screen check is needed.
		boolean forward = driving && client.options.keyUp.isDown();
		boolean back = driving && client.options.keyDown.isDown();
		boolean whistle = driving && client.options.keyJump.isDown();

		boolean changed = forward != lastForward || back != lastBack || whistle != lastWhistle;
		if ((changed || driving != wasDriving) && Platform.INSTANCE.canSendToServer(DriverInputPayload.TYPE)) {
			Platform.INSTANCE.sendToServer(new DriverInputPayload(forward, back, whistle));
		}

		lastForward = forward;
		lastBack = back;
		lastWhistle = whistle;
		wasDriving = driving;
	}
}
