package com.zacmods.ironhorse.forge;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameRules;

import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.RegistryManager;

import com.zacmods.ironhorse.network.DriverInputPayload;
import com.zacmods.ironhorse.platform.Platform;
import com.zacmods.ironhorse.platform.Stored;

/** Iron Horse's Forge-specific pieces, found through META-INF/services. */
public final class ForgePlatform implements Platform {
	@Override
	public String loaderName() {
		return "Forge";
	}

	@Override
	public <V, T extends V> T register(Registry<V> registry, ResourceLocation id, T value) {
		// Forge 1.20.1 keeps its own copy of most registries and locks vanilla's view of them, so
		// those go straight to Forge's. The rest (creative tabs...) are plain vanilla registries.
		ForgeRegistry<V> forge = RegistryManager.ACTIVE.getRegistry(registry.key().location());
		if (forge != null) {
			forge.register(id, value);
			return value;
		}
		return Registry.register(registry, id, value);
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T> Stored<T> stored(ResourceLocation id, Codec<T> codec) {
		ForgeStore.addCodec(id, codec);
		return new Stored<>() {
			@Override
			public @Nullable T get(Object holder) {
				ForgeStore store = ForgeStore.of(holder, false);
				return store == null ? null : (T) store.get(id);
			}

			@Override
			public void set(Object holder, T value) {
				// Entities and levels are always saved whole, so there is nothing to mark as changed.
				ForgeStore store = ForgeStore.of(holder, true);
				if (store != null) {
					store.put(id, value);
				}
			}

			@Override
			public @Nullable T remove(Object holder) {
				ForgeStore store = ForgeStore.of(holder, false);
				return store == null ? null : (T) store.remove(id);
			}
		};
	}

	@Override
	public CreativeModeTab.Builder creativeTab() {
		return CreativeModeTab.builder();
	}

	@Override
	public GameRules.Key<GameRules.BooleanValue> booleanGameRule(String name, GameRules.Category category, boolean defaultValue) {
		// Forge makes vanilla's registration method public.
		return GameRules.register(name, category, GameRules.BooleanValue.create(defaultValue));
	}

	@Override
	public int burnTime(ItemStack stack) {
		return stack.isEmpty() ? 0 : Math.max(0, ForgeHooks.getBurnTime(stack, RecipeType.SMELTING));
	}

	@Override
	public boolean canSendDriverInput() {
		return Client.canSend();
	}

	@Override
	public void sendDriverInput(DriverInputPayload payload) {
		ForgeNetwork.CHANNEL.sendToServer(payload);
	}

	/** Kept apart so a dedicated server never loads client classes. */
	private static final class Client {
		static boolean canSend() {
			ClientPacketListener connection = Minecraft.getInstance().getConnection();
			return connection != null && ForgeNetwork.CHANNEL.isRemotePresent(connection.getConnection());
		}
	}
}
