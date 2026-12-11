package com.ironhorse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.resources.Identifier;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import com.ironhorse.network.ModNetworking;
import com.ironhorse.registry.ModAttachments;
import com.ironhorse.registry.ModBlocks;
import com.ironhorse.registry.ModEntities;
import com.ironhorse.registry.ModItems;
import com.ironhorse.registry.ModSounds;
import com.ironhorse.train.Couplings;
import com.ironhorse.train.GuideBook;
import com.ironhorse.train.TrainInteractions;

/**
 * Iron Horse: drivable steam locomotives, train couplings and railway decorations.
 */
public class IronHorse implements ModInitializer {
	public static final String MOD_ID = "ironhorse";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		// Order matters: items reference blocks and entity types.
		ModSounds.init();
		ModBlocks.init();
		ModEntities.init();
		ModItems.init();
		ModAttachments.init();
		ModNetworking.init();
		TrainInteractions.init();
		GuideBook.init();
		// Steer coupled cars after every cart in every level has moved this tick.
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getAllLevels().forEach(Couplings::steerFollowers));

		LOGGER.info("Iron Horse loaded. All aboard!");
	}
}
