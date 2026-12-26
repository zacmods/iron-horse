package com.zacmods.ironhorse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

import com.zacmods.ironhorse.platform.Platform;
import com.zacmods.ironhorse.registry.ModAttachments;
import com.zacmods.ironhorse.registry.ModBlockEntities;
import com.zacmods.ironhorse.registry.ModBlocks;
import com.zacmods.ironhorse.registry.ModEntities;
import com.zacmods.ironhorse.registry.ModItems;
import com.zacmods.ironhorse.registry.ModRecipes;
import com.zacmods.ironhorse.registry.ModSounds;
import com.zacmods.ironhorse.train.Couplings;
import com.zacmods.ironhorse.train.GuideBook;
import com.zacmods.ironhorse.train.LeverLinks;
import com.zacmods.ironhorse.train.TrainChunkLoading;
import com.zacmods.ironhorse.train.TrainInteractions;

/**
 * Iron Horse: drivable steam locomotives, train couplings and railway decorations.
 *
 * <p>This is the part shared by the Fabric and Forge versions. Each loader calls
 * {@link #init()} once while the game registers its content, and passes its events to the
 * {@code on...} methods below.
 */
public final class IronHorse {
	public static final String MOD_ID = "zacs_ironhorse";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static boolean registered;

	private IronHorse() {
	}

	public static ResourceLocation id(String path) {
		return new ResourceLocation(MOD_ID, path);
	}

	/** Registers every sound, block, item, vehicle, saved-data type, ticket and game rule. */
	public static void init() {
		if (registered) {
			return;
		}
		registered = true;
		// Order matters: items reference blocks and entity types.
		ModSounds.init();
		ModBlocks.init();
		ModBlockEntities.init();
		ModEntities.init();
		ModItems.init();
		ModRecipes.init();
		ModAttachments.init();
		TrainChunkLoading.init();
		LOGGER.info("Iron Horse loaded on {}. All aboard!", Platform.INSTANCE.loaderName());
	}

	// ---------------------------------------------------------------- events

	/** An entity left a server level (unloaded or removed). */
	public static void onEntityUnload(Entity entity, ServerLevel level) {
		Couplings.onCartRemoved(entity);
		TrainChunkLoading.onRemoved(entity, level);
	}

	/** End of every server tick: steer coupled cars after every cart in every level has moved. */
	public static void onServerTickEnd(MinecraftServer server) {
		server.getAllLevels().forEach(Couplings::steerFollowers);
	}

	/** A server level has loaded. */
	public static void onLevelLoad(ServerLevel level) {
		TrainChunkLoading.onLevelLoad(level);
	}

	/** A player joined the server. */
	public static void onPlayerJoin(ServerPlayer player) {
		GuideBook.giveIfNew(player);
	}

	/** A player left the server. */
	public static void onPlayerLeave(ServerPlayer player) {
		LeverLinks.onDisconnect(player);
		TrainInteractions.onDisconnect(player);
	}

	/** A player right-clicked an entity. PASS means "carry on as normal". */
	public static InteractionResult onUseEntity(Player player, Level level, InteractionHand hand, Entity entity) {
		return TrainInteractions.onUseEntity(player, level, hand, entity);
	}

	/** A player right-clicked a block. PASS means "carry on as normal". */
	public static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		return LeverLinks.onUseBlock(player, level, hand, hit);
	}
}
