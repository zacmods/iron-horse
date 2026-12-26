package com.zacmods.ironhorse;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Small helpers for reading saved data with defaults, as newer Minecraft's ValueInput does. */
public final class NbtCompat {
	private NbtCompat() {
	}

	/** The int saved under {@code key}, or {@code fallback} if there isn't one. */
	public static int getIntOr(CompoundTag tag, String key, int fallback) {
		return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getInt(key) : fallback;
	}

	/** The long saved under {@code key}, or {@code fallback} if there isn't one. */
	public static long getLongOr(CompoundTag tag, String key, long fallback) {
		return tag.contains(key, Tag.TAG_ANY_NUMERIC) ? tag.getLong(key) : fallback;
	}
}
