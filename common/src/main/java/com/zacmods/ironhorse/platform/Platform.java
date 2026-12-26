package com.zacmods.ironhorse.platform;

import java.util.ServiceLoader;

import com.mojang.serialization.Codec;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;

import com.zacmods.ironhorse.network.DriverInputPayload;

/**
 * The few things Fabric and Forge do differently. Each loader's part of the mod supplies one
 * of these (listed in META-INF/services), and the shared code goes through {@link #INSTANCE}.
 */
public interface Platform {
	Platform INSTANCE = ServiceLoader.load(Platform.class, Platform.class.getClassLoader())
			.findFirst()
			.orElseThrow(() -> new IllegalStateException("No Iron Horse platform found"));

	/** "Fabric" or "Forge". */
	String loaderName();

	/**
	 * Registers {@code value} under {@code id} and returns it. Forge 1.20.1 refuses vanilla's
	 * {@code Registry.register} for the registries it manages, so each loader does it its own way.
	 */
	<V, T extends V> T register(Registry<V> registry, ResourceLocation id, T value);

	/** Creates saved data under {@code id}, written with {@code codec}. Call while the mod registers its content. */
	<T> Stored<T> stored(ResourceLocation id, Codec<T> codec);

	/** A fresh builder for the mod's creative tab. */
	CreativeModeTab.Builder creativeTab();

	/**
	 * How long a furnace burns one of the stack (0 if it isn't fuel). On 1.20.1 each loader keeps
	 * its own fuel list (Fabric's FuelRegistry, Forge's burn times).
	 */
	int burnTime(ItemStack stack);

	/**
	 * Registers a true/false game rule. 1.20.1 keeps vanilla's registration method private:
	 * Fabric API has its own, and Forge opens vanilla's.
	 */
	GameRules.Key<GameRules.BooleanValue> booleanGameRule(String name, GameRules.Category category, boolean defaultValue);

	/** Whether the server the client is connected to has Iron Horse's channel (client only). */
	boolean canSendDriverInput();

	/** Sends the driver's keys to the server (client only). */
	void sendDriverInput(DriverInputPayload payload);
}
