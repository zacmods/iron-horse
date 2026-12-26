package com.zacmods.ironhorse.forge;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.Level;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryManager;

import com.zacmods.ironhorse.IronHorse;

/** Starts Iron Horse on Forge and connects Forge's events to the shared code. */
@Mod(IronHorse.MOD_ID)
public final class IronHorseForge {
	private static boolean registered;

	public IronHorseForge() {
		// Forge before 1.21.6 has one event bus for the mod's loading events and one for the game's.
		IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
		modBus.addListener(IronHorseForge::registerAll);
		ForgeNetwork.init();

		IEventBus game = MinecraftForge.EVENT_BUS;
		game.addGenericListener(Entity.class, (AttachCapabilitiesEvent<Entity> event) -> {
			if (event.getObject() instanceof AbstractMinecart) {
				event.addCapability(ForgeStore.KEY, new ForgeStore());
			}
		});
		game.addGenericListener(Level.class, (AttachCapabilitiesEvent<Level> event) -> {
			if (event.getObject() instanceof ServerLevel) {
				event.addCapability(ForgeStore.KEY, new ForgeStore());
			}
		});

		// Cancelling the event makes Forge use the result set on it.
		game.addListener((PlayerInteractEvent.EntityInteractSpecific event) -> {
			InteractionResult result = IronHorse.onUseEntity(event.getEntity(), event.getLevel(), event.getHand(), event.getTarget());
			if (result != InteractionResult.PASS) {
				event.setCanceled(true);
				event.setCancellationResult(result);
			}
		});
		game.addListener((PlayerInteractEvent.RightClickBlock event) -> {
			InteractionResult result = IronHorse.onUseBlock(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
			if (result != InteractionResult.PASS) {
				event.setCanceled(true);
				event.setCancellationResult(result);
			}
		});
		game.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				IronHorse.onPlayerJoin(player);
			}
		});
		game.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				IronHorse.onPlayerLeave(player);
			}
		});
		game.addListener((EntityLeaveLevelEvent event) -> {
			if (event.getLevel() instanceof ServerLevel level) {
				IronHorse.onEntityUnload(event.getEntity(), level);
			}
		});
		game.addListener((LevelEvent.Load event) -> {
			if (event.getLevel() instanceof ServerLevel level) {
				IronHorse.onLevelLoad(level);
			}
		});
		game.addListener((TickEvent.ServerTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END) {
				IronHorse.onServerTickEnd(event.getServer());
			}
		});

		if (FMLEnvironment.dist == Dist.CLIENT) {
			IronHorseForgeClient.init(modBus);
		}
	}

	/**
	 * The shared code registers everything (blocks, items, vehicles, sounds, game rules...) in one
	 * go. Forge only opens a registry while its own RegisterEvent runs, so for that one call every
	 * registry is opened. Afterwards they are closed again, except the one whose event is running
	 * now; each of the others is opened again by Forge when its own event comes round.
	 */
	private static void registerAll(RegisterEvent event) {
		if (registered) {
			return;
		}
		registered = true;
		List<ForgeRegistry<?>> opened = new ArrayList<>();
		for (var key : BuiltInRegistries.REGISTRY.registryKeySet()) {
			ForgeRegistry<?> registry = RegistryManager.ACTIVE.getRegistry(key.location());
			if (registry != null) {
				registry.unfreeze();
				if (!key.equals(event.getRegistryKey())) {
					opened.add(registry);
				}
			}
		}
		try {
			IronHorse.init();
		} finally {
			opened.forEach(ForgeRegistry::freeze);
		}
	}
}
