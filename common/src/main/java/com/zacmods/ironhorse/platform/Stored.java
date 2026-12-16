package com.zacmods.ironhorse.platform;

import org.jspecify.annotations.Nullable;

/**
 * A piece of data the mod saves on an entity, a chunk or a level. Fabric and NeoForge each have
 * their own way of doing this; {@link Platform#stored} gives the right one.
 */
public interface Stored<T> {
	/** The value saved on {@code holder} (an entity, chunk or level), or null if there is none. */
	@Nullable T get(Object holder);

	/** Saves {@code value} on {@code holder}. */
	void set(Object holder, T value);

	/** Removes the value from {@code holder}, returning what was there (or null). */
	@Nullable T remove(Object holder);
}
