package com.zacmods.ironhorse.registry;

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

	private ModAttachments() {
	}

	public static void init() {
	}
}
