package com.zacmods.ironhorse.platform;

import java.util.ServiceLoader;

import com.mojang.serialization.Codec;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/**
 * The few things Fabric, NeoForge and Forge do differently. Each loader's part of the mod supplies one
 * of these (listed in META-INF/services), and the shared code goes through {@link #INSTANCE}.
 */
public interface Platform {
	Platform INSTANCE = ServiceLoader.load(Platform.class, Platform.class.getClassLoader())
			.findFirst()
			.orElseThrow(() -> new IllegalStateException("No Iron Horse platform found"));

	/** "Fabric", "NeoForge" or "Forge". */
	String loaderName();

	/** Creates saved data under {@code id}, written with {@code codec}. Call while the mod registers its content. */
	<T> Stored<T> stored(ResourceLocation id, Codec<T> codec);

	/** A fresh builder for the mod's creative tab. */
	CreativeModeTab.Builder creativeTab();

	/**
	 * How long a furnace burns one of the stack (0 if it isn't fuel). On 1.21.1 each loader keeps
	 * its own fuel list (Fabric's FuelRegistry, NeoForge's furnace fuel data map).
	 */
	int burnTime(ItemStack stack);

	/** Client only: whether the server understands this message. */
	boolean canSendToServer(CustomPacketPayload.Type<?> type);

	/** Client only: sends a message to the server. */
	void sendToServer(CustomPacketPayload payload);
}
