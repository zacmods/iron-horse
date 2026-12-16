package com.zacmods.ironhorse.fabric;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;

import com.zacmods.ironhorse.platform.Platform;
import com.zacmods.ironhorse.platform.Stored;

/** Iron Horse's Fabric-specific pieces, found through META-INF/services. */
public final class FabricPlatform implements Platform {
	@Override
	public String loaderName() {
		return "Fabric";
	}

	@Override
	public <T> Stored<T> stored(Identifier id, Codec<T> codec) {
		AttachmentType<T> type = AttachmentRegistry.create(id, builder -> builder.persistent(codec));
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
		return FabricCreativeModeTab.builder();
	}

	@Override
	public boolean canSendToServer(CustomPacketPayload.Type<?> type) {
		return Client.canSend(type);
	}

	@Override
	public void sendToServer(CustomPacketPayload payload) {
		Client.send(payload);
	}

	/** Kept apart so a dedicated server never loads client networking classes. */
	private static final class Client {
		static boolean canSend(CustomPacketPayload.Type<?> type) {
			return ClientPlayNetworking.canSend(type);
		}

		static void send(CustomPacketPayload payload) {
			ClientPlayNetworking.send(payload);
		}
	}
}
