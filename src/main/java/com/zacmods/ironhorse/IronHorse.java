package com.zacmods.ironhorse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.resources.Identifier;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import com.zacmods.ironhorse.network.ModNetworking;
import com.zacmods.ironhorse.registry.ModAttachments;
import com.zacmods.ironhorse.registry.ModBlocks;
import com.zacmods.ironhorse.registry.ModBlockEntities;
import com.zacmods.ironhorse.registry.ModEntities;
import com.zacmods.ironhorse.registry.ModItems;
import com.zacmods.ironhorse.registry.ModSounds;
import com.zacmods.ironhorse.train.Couplings;
import com.zacmods.ironhorse.train.GuideBook;
import com.zacmods.ironhorse.train.LeverLinks;
import com.zacmods.ironhorse.train.TrainChunkLoading;
import com.zacmods.ironhorse.train.TrainInteractions;

/**
 * Iron Horse: drivable steam locomotives, train couplings and railway decorations.
 */
public class IronHorse implements ModInitializer {
	public static final String MOD_ID = "zacs_ironhorse";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		// Order matters: items reference blocks and entity types.
		ModSounds.init();
		ModBlocks.init();
		ModBlockEntities.init();
		ModEntities.init();
		ModItems.init();
		ModAttachments.init();
		ModNetworking.init();
		TrainInteractions.init();
		GuideBook.init();
		LeverLinks.init();
		// Steer coupled cars after every cart in every level has moved this tick.
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> Couplings.onCartRemoved(entity));
		ServerEntityEvents.ENTITY_UNLOAD.register(TrainChunkLoading::onRemoved);
		TrainChunkLoading.init();
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getAllLevels().forEach(Couplings::steerFollowers));

		LOGGER.info("Iron Horse loaded. All aboard!");
	}
}
