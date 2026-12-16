package com.zacmods.ironhorse.neoforge;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import com.zacmods.ironhorse.IronHorse;
import com.zacmods.ironhorse.network.DriverInputPayload;
import com.zacmods.ironhorse.network.ModNetworking;

/** Starts Iron Horse on NeoForge and connects NeoForge's events to the shared code. */
@Mod(IronHorse.MOD_ID)
public final class IronHorseNeoForge {
	public IronHorseNeoForge(IEventBus modBus) {
		// NeoForge opens every registry for the whole registration phase, so the shared code
		// registers everything in one go at the first chance.
		modBus.addListener(RegisterEvent.class, event -> IronHorse.init());
		modBus.addListener(RegisterPayloadHandlersEvent.class, IronHorseNeoForge::registerPayloads);

		IEventBus game = NeoForge.EVENT_BUS;
		game.addListener(PlayerInteractEvent.EntityInteract.class, event -> {
			InteractionResult result = IronHorse.onUseEntity(event.getEntity(), event.getLevel(), event.getHand(), event.getTarget());
			if (result != InteractionResult.PASS) {
				event.setCanceled(true);
				event.setCancellationResult(result);
			}
		});
		game.addListener(PlayerInteractEvent.RightClickBlock.class, event -> {
			InteractionResult result = IronHorse.onUseBlock(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
			if (result != InteractionResult.PASS) {
				event.setCanceled(true);
				event.setCancellationResult(result);
			}
		});
		game.addListener(PlayerEvent.PlayerLoggedInEvent.class, event -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				IronHorse.onPlayerJoin(player);
			}
		});
		game.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				IronHorse.onPlayerLeave(player);
			}
		});
		game.addListener(EntityLeaveLevelEvent.class, event -> {
			if (event.getLevel() instanceof ServerLevel level) {
				IronHorse.onEntityUnload(event.getEntity(), level);
			}
		});
		game.addListener(LevelEvent.Load.class, event -> {
			if (event.getLevel() instanceof ServerLevel level) {
				IronHorse.onLevelLoad(level);
			}
		});
		game.addListener(ServerTickEvent.Post.class, event -> IronHorse.onServerTickEnd(event.getServer()));
	}

	private static void registerPayloads(RegisterPayloadHandlersEvent event) {
		// Optional, so a player with Iron Horse can still join a server without it.
		event.registrar("1").optional().playToServer(DriverInputPayload.TYPE, DriverInputPayload.CODEC, (payload, context) -> {
			if (context.player() instanceof ServerPlayer player) {
				ModNetworking.handleDriverInput(player, payload);
			}
		});
	}
}
