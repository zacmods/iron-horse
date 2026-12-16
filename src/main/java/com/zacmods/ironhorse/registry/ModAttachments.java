package com.zacmods.ironhorse.registry;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

import com.zacmods.ironhorse.IronHorse;

public final class ModAttachments {
	private static final Codec<UUID> UUID_STRING_CODEC = Codec.STRING.xmap(UUID::fromString, UUID::toString);

	/**
	 * Stored on a minecart that is coupled behind another one: the UUID of the cart it follows.
	 * Works on any minecart, vanilla ones included, and is saved with the world.
	 */
	public static final AttachmentType<UUID> LEADER = AttachmentRegistry.create(
			IronHorse.id("coupled_leader"),
			builder -> builder.persistent(UUID_STRING_CODEC)
	);

	/**
	 * Stored on a chunk: for each lever frame in it (keyed by its packed position), the packed
	 * position of the signal or points each of its four levers works (Long.MIN_VALUE for none).
	 */
	public static final AttachmentType<Map<String, List<Long>>> LEVER_LINKS = AttachmentRegistry.create(
			IronHorse.id("lever_links"),
			builder -> builder.persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG.listOf()))
	);

	/** Stored on a chunk: the name of each station name sign in it, keyed by its packed position. */
	public static final AttachmentType<Map<String, String>> STATION_NAMES = AttachmentRegistry.create(
			IronHorse.id("station_names"),
			builder -> builder.persistent(Codec.unboundedMap(Codec.STRING, Codec.STRING))
	);

	/** Stored on a level: the chunk (x in the high half, z in the low) of each automatic engine, by its UUID. */
	public static final AttachmentType<Map<String, Long>> TRAIN_CHUNKS = AttachmentRegistry.create(
			IronHorse.id("train_chunks"),
			builder -> builder.persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG))
	);

	/** Stored on a chunk: each goods loader's and unloader's item filter and wait setting, by its packed position. */
	public static final AttachmentType<Map<String, String>> LOADER_SETTINGS = AttachmentRegistry.create(
			IronHorse.id("loader_settings"),
			builder -> builder.persistent(Codec.unboundedMap(Codec.STRING, Codec.STRING))
	);

	private ModAttachments() {
	}

	public static void init() {
	}
}
