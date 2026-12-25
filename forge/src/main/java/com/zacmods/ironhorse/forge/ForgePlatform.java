package com.zacmods.ironhorse.forge;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.chunk.ChunkAccess;

import net.minecraftforge.network.PacketDistributor;

import com.zacmods.ironhorse.platform.Platform;
import com.zacmods.ironhorse.platform.Stored;

/** Iron Horse's Forge-specific pieces, found through META-INF/services. */
public final class ForgePlatform implements Platform {
	@Override
	public String loaderName() {
		return "Forge";
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T> Stored<T> stored(ResourceLocation id, Codec<T> codec) {
		ForgeStore.addCodec(id, codec);
		return new Stored<>() {
			@Override
			public @Nullable T get(Object holder) {
				ForgeStore store = ForgeStore.of(holder);
				return store == null ? null : (T) store.get(id);
			}

			@Override
			public void set(Object holder, T value) {
				ForgeStore store = ForgeStore.of(holder);
				if (store != null) {
					store.put(id, value);
					changed(holder);
				}
			}

			@Override
			public @Nullable T remove(Object holder) {
				ForgeStore store = ForgeStore.of(holder);
				T old = store == null ? null : (T) store.remove(id);
				if (old != null) {
					changed(holder);
				}
				return old;
			}
		};
	}

	/** Entities and levels are always saved whole; a chunk is only saved once it is marked changed. */
	private static void changed(Object holder) {
		if (holder instanceof ChunkAccess chunk) {
			chunk.markUnsaved();
		}
	}

	@Override
	public CreativeModeTab.Builder creativeTab() {
		return CreativeModeTab.builder();
	}

	@Override
	public boolean canSendToServer(CustomPacketPayload.Type<?> type) {
		return Client.canSend();
	}

	@Override
	public void sendToServer(CustomPacketPayload payload) {
		ForgeNetwork.CHANNEL.send(payload, PacketDistributor.SERVER.noArg());
	}

	/** Kept apart so a dedicated server never loads client classes. */
	private static final class Client {
		static boolean canSend() {
			ClientPacketListener connection = Minecraft.getInstance().getConnection();
			return connection != null && ForgeNetwork.CHANNEL.isRemotePresent(connection.getConnection());
		}
	}
}
