package com.zacmods.ironhorse.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

import com.zacmods.ironhorse.IronHorse;
import com.zacmods.ironhorse.platform.Platform;

public final class ModSounds {
	public static final SoundEvent LOCOMOTIVE_WHISTLE = register("locomotive_whistle");
	public static final SoundEvent LOCOMOTIVE_CHUFF = register("locomotive_chuff");
	public static final SoundEvent CROSSING_BELL = register("crossing_bell");
	public static final SoundEvent STATION_CHIME = register("station_chime");
	public static final SoundEvent DIESEL_HORN = register("diesel_horn");
	public static final SoundEvent DIESEL_ENGINE = register("diesel_engine");
	public static final SoundEvent ELECTRIC_HUM = register("electric_hum");

	private ModSounds() {
	}

	private static SoundEvent register(String name) {
		ResourceLocation id = IronHorse.id(name);
		return Platform.INSTANCE.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void init() {
		// Loads the class so the static fields above get registered.
	}
}
