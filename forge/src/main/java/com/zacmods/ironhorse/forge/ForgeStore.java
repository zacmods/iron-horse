package com.zacmods.ironhorse.forge;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.chunk.LevelChunk;

import net.minecraftforge.common.capabilities.AutoRegisterCapability;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

import com.zacmods.ironhorse.IronHorse;

/**
 * Forge has no data attachments, so the mod keeps its saved values in one capability, attached
 * to minecarts and levels (see {@link IronHorseForge}). It holds every value the mod stores on
 * that object, each saved under its own id with its own codec.
 *
 * <p>What the mod stores on a chunk (station names, lever links, loader settings) is kept by the
 * chunk's level, under the chunk's position, the same as on the newer Forge versions.
 */
@AutoRegisterCapability
public final class ForgeStore implements ICapabilitySerializable<CompoundTag> {
	public static final Capability<ForgeStore> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});

	/** The id the capability is attached under. */
	public static final ResourceLocation KEY = IronHorse.id("data");

	/** The codec for each stored value, by id. Filled while the mod registers its content. */
	private static final Map<ResourceLocation, Codec<?>> CODECS = new ConcurrentHashMap<>();

	/** Where a level's store saves what belongs to its chunks. */
	private static final String CHUNKS = "chunks";

	private final Map<ResourceLocation, Object> values = new HashMap<>();
	/** On a level: the values stored on each of its chunks that has any, by "x,z". */
	private final Map<String, ForgeStore> chunks = new HashMap<>();
	private final LazyOptional<ForgeStore> self = LazyOptional.of(() -> this);

	static void addCodec(ResourceLocation id, Codec<?> codec) {
		if (CODECS.putIfAbsent(id, codec) != null) {
			throw new IllegalStateException("Stored value " + id + " registered twice");
		}
	}

	/**
	 * The store on {@code holder}, or null if it has none (a removed entity, a client level, a chunk
	 * with nothing stored on it unless {@code create} is set...).
	 */
	static @Nullable ForgeStore of(Object holder, boolean create) {
		if (holder instanceof LevelChunk chunk) {
			ForgeStore level = of(chunk.getLevel(), create);
			if (level == null) {
				return null;
			}
			String key = chunk.getPos().x + "," + chunk.getPos().z;
			return create ? level.chunks.computeIfAbsent(key, k -> new ForgeStore()) : level.chunks.get(key);
		}
		if (!(holder instanceof ICapabilityProvider provider)) {
			return null;
		}
		return provider.getCapability(CAPABILITY).resolve().orElse(null);
	}

	@Nullable Object get(ResourceLocation id) {
		return this.values.get(id);
	}

	void put(ResourceLocation id, Object value) {
		this.values.put(id, value);
	}

	@Nullable Object remove(ResourceLocation id) {
		return this.values.remove(id);
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
		return CAPABILITY.orEmpty(capability, this.self);
	}

	@Override
	@SuppressWarnings("unchecked")
	public CompoundTag serializeNBT() {
		CompoundTag tag = new CompoundTag();
		this.values.forEach((id, value) -> {
			Codec<Object> codec = (Codec<Object>) CODECS.get(id);
			if (codec != null) {
				codec.encodeStart(NbtOps.INSTANCE, value)
						.resultOrPartial(error -> IronHorse.LOGGER.error("Could not save {}: {}", id, error))
						.ifPresent(encoded -> tag.put(id.toString(), encoded));
			}
		});
		CompoundTag byChunk = new CompoundTag();
		this.chunks.forEach((key, store) -> {
			if (!store.values.isEmpty()) {
				byChunk.put(key, store.serializeNBT());
			}
		});
		if (!byChunk.isEmpty()) {
			tag.put(CHUNKS, byChunk);
		}
		return tag;
	}

	@Override
	public void deserializeNBT(CompoundTag tag) {
		this.values.clear();
		this.chunks.clear();
		CompoundTag byChunk = tag.getCompound(CHUNKS);
		for (String key : byChunk.getAllKeys()) {
			ForgeStore store = new ForgeStore();
			store.deserializeNBT(byChunk.getCompound(key));
			this.chunks.put(key, store);
		}
		for (String key : tag.getAllKeys()) {
			ResourceLocation id = ResourceLocation.tryParse(key);
			Codec<?> codec = id == null ? null : CODECS.get(id);
			Tag encoded = tag.get(key);
			if (codec == null || encoded == null) {
				continue;
			}
			codec.parse(NbtOps.INSTANCE, encoded)
					.resultOrPartial(error -> IronHorse.LOGGER.error("Could not load {}: {}", id, error))
					.ifPresent(value -> this.values.put(id, value));
		}
	}
}
