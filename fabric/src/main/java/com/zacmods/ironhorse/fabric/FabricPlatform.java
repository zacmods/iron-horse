package com.zacmods.ironhorse.fabric;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.registry.FuelRegistry;

import com.zacmods.ironhorse.network.DriverInputPayload;
import com.zacmods.ironhorse.platform.Platform;
import com.zacmods.ironhorse.platform.Stored;

/** Iron Horse's Fabric-specific pieces, found through META-INF/services. */
public final class FabricPlatform implements Platform {
	@Override
	public String loaderName() {
		return "Fabric";
	}

	@Override
	public <V, T extends V> T register(Registry<V> registry, ResourceLocation id, T value) {
		return Registry.register(registry, id, value);
	}

	@Override
	public <T> Stored<T> stored(ResourceLocation id, Codec<T> codec) {
		AttachmentType<T> type = AttachmentRegistry.<T>builder().persistent(codec).buildAndRegister(id);
		return new Stored<>() {
			@Override
			public @Nullable T get(Object holder) {
				return ((AttachmentTarget) holder).getAttached(type);
			}

			@Override
			public void set(Object holder, T value) {
				((AttachmentTarget) holder).setAttached(type, value);
			}

			@Override
			public @Nullable T remove(Object holder) {
				return ((AttachmentTarget) holder).removeAttached(type);
			}
		};
	}

	@Override
	public CreativeModeTab.Builder creativeTab() {
		return FabricItemGroup.builder();
	}

	@Override
	public GameRules.Key<GameRules.BooleanValue> booleanGameRule(String name, GameRules.Category category, boolean defaultValue) {
		return GameRuleRegistry.register(name, category, GameRuleFactory.createBooleanRule(defaultValue));
	}

	@Override
	public boolean canSendDriverInput() {
		return Client.canSend();
	}

	@Override
	public void sendDriverInput(DriverInputPayload payload) {
		Client.send(payload);
	}

	/** Kept apart so a dedicated server never loads client networking classes. */
	private static final class Client {
		static boolean canSend() {
			return ClientPlayNetworking.canSend(DriverInputPayload.ID);
		}

		static void send(DriverInputPayload payload) {
			FriendlyByteBuf buf = PacketByteBufs.create();
			payload.write(buf);
			ClientPlayNetworking.send(DriverInputPayload.ID, buf);
		}
	}

	@Override
	public int burnTime(ItemStack stack) {
		Integer time = stack.isEmpty() ? null : FuelRegistry.INSTANCE.get(stack.getItem());
		return time == null ? 0 : Math.max(0, time);
	}
}
