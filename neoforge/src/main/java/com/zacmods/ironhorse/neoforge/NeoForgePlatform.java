package com.zacmods.ironhorse.neoforge;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.Registry;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;

import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import com.zacmods.ironhorse.platform.Platform;
import com.zacmods.ironhorse.platform.Stored;

/** Iron Horse's NeoForge-specific pieces, found through META-INF/services. */
public final class NeoForgePlatform implements Platform {
	@Override
	public String loaderName() {
		return "NeoForge";
	}

	@Override
	public <T> Stored<T> stored(ResourceLocation id, Codec<T> codec) {
		// No default value: the shared code only ever asks whether something is there.
		AttachmentType<T> type = AttachmentType.<T>builder(() -> null)
				// Saved as {value: ...}, the shape NeoForge uses from 1.21.6 on, so couplings, station names
				// and the rest survive when a world is upgraded. The bare shape is what this version saved
				// at first; it can still be read.
				.serialize(Codec.withAlternative(codec.fieldOf("value").codec(), codec))
				.build();
		Registry.register(NeoForgeRegistries.ATTACHMENT_TYPES, id, type);
		return new Stored<>() {
			@Override
			public @Nullable T get(Object holder) {
				return ((IAttachmentHolder) holder).getExistingDataOrNull(type);
			}

			@Override
			public void set(Object holder, T value) {
				((IAttachmentHolder) holder).setData(type, value);
			}

			@Override
			public @Nullable T remove(Object holder) {
				return ((IAttachmentHolder) holder).removeData(type);
			}
		};
	}

	@Override
	public CreativeModeTab.Builder creativeTab() {
		return CreativeModeTab.builder();
	}

	@Override
	public boolean canSendToServer(CustomPacketPayload.Type<?> type) {
		return Client.canSend(type);
	}

	@Override
	public void sendToServer(CustomPacketPayload payload) {
		Client.send(payload);
	}

	/** Kept apart so a dedicated server never loads client classes. */
	private static final class Client {
		static boolean canSend(CustomPacketPayload.Type<?> type) {
			ClientPacketListener connection = Minecraft.getInstance().getConnection();
			return connection != null && connection.hasChannel(type.id());
		}

		static void send(CustomPacketPayload payload) {
			PacketDistributor.sendToServer(payload);
		}
	}

	@Override
	public int burnTime(ItemStack stack) {
		return stack.isEmpty() ? 0 : Math.max(0, stack.getBurnTime(RecipeType.SMELTING));
	}
}
