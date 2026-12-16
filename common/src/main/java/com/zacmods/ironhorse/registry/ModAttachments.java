package com.zacmods.ironhorse.registry;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import com.zacmods.ironhorse.platform.Platform;
import com.zacmods.ironhorse.platform.Stored;

import com.zacmods.ironhorse.IronHorse;

public final class ModAttachments {
	private static final Codec<UUID> UUID_STRING_CODEC = Codec.STRING.xmap(UUID::fromString, UUID::toString);

	/**
	 * Stored on a minecart that is coupled behind another one: the UUID of the cart it follows.
	 * Works on any minecart, vanilla ones included, and is saved with the world.
	 */
	public static final Stored<UUID> LEADER = Platform.INSTANCE.stored(
			IronHorse.id("coupled_leader"), UUID_STRING_CODEC);

	/**
	 * Stored on a chunk: for each lever frame in it (keyed by its packed position), the packed
	 * position of the signal or points each of its four levers works (Long.MIN_VALUE for none).
	 */
	public static final Stored<Map<String, List<Long>>> LEVER_LINKS = Platform.INSTANCE.stored(
			IronHorse.id("lever_links"), Codec.unboundedMap(Codec.STRING, Codec.LONG.listOf()));

	/** Stored on a chunk: the name of each station name sign in it, keyed by its packed position. */
	public static final Stored<Map<String, String>> STATION_NAMES = Platform.INSTANCE.stored(
			IronHorse.id("station_names"), Codec.unboundedMap(Codec.STRING, Codec.STRING));

	/** Stored on a level: the chunk (x in the high half, z in the low) of each automatic engine, by its UUID. */
	public static final Stored<Map<String, Long>> TRAIN_CHUNKS = Platform.INSTANCE.stored(
			IronHorse.id("train_chunks"), Codec.unboundedMap(Codec.STRING, Codec.LONG));

	/** Stored on a chunk: each goods loader's and unloader's item filter and wait setting, by its packed position. */
	public static final Stored<Map<String, String>> LOADER_SETTINGS = Platform.INSTANCE.stored(
			IronHorse.id("loader_settings"), Codec.unboundedMap(Codec.STRING, Codec.STRING));

	private ModAttachments() {
	}

	public static void init() {
	}
}
