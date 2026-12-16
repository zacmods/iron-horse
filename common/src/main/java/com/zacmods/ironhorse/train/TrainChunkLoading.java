package com.zacmods.ironhorse.train;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.ChunkPos;
import com.mojang.serialization.Codec;

import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;

import com.zacmods.ironhorse.IronHorse;
import com.zacmods.ironhorse.entity.LocomotiveEntity;
import com.zacmods.ironhorse.registry.ModAttachments;

/**
 * Engines running automatically keep the chunks round them loaded, so a train keeps working its
 * line when nobody is near. Each engine renews a short-lived ticket every second: when it stops
 * running automatically (or the gamerule is turned off) the ticket simply runs out.
 *
 * <p>Where automatic engines were is also saved with the world, and those chunks are woken when
 * the world loads, so trains carry on after a restart.
 *
 * <p>Turn it off with {@code /gamerule zacs_ironhorse:trains_keep_chunks_loaded false}.
 */
public final class TrainChunkLoading {
	/** Chunks within this many are loaded; within RADIUS - 2 (a 5 x 5 square) things move. */
	public static final int RADIUS = 4;
	private static final int REFRESH_TICKS = 20;
	private static final long TICKET_TICKS = 100L;

	public static final TicketType TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE, IronHorse.id("train"),
			new TicketType(TICKET_TICKS, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE));

	public static final GameRule<Boolean> KEEP_LOADED = Registry.register(BuiltInRegistries.GAME_RULE,
			IronHorse.id("trains_keep_chunks_loaded"),
			new GameRule<>(GameRuleCategory.UPDATES, GameRuleType.BOOL, BooleanArgument.INSTANCE,
					GameRuleTypeVisitor::visitBoolean, Codec.BOOL, on -> on ? 1 : 0, true, FeatureFlagSet.of()));

	private TrainChunkLoading() {
	}

	/** Registers the ticket type and game rule (by loading this class). */
	public static void init() {
	}

	/**
	 * When a level loads, wake the chunks where automatic engines were when the world was saved;
	 * once they are running again they renew their own tickets.
	 */
	public static void onLevelLoad(ServerLevel level) {
		Map<String, Long> saved = ModAttachments.TRAIN_CHUNKS.get(level);
		if (saved == null || !level.getGameRules().get(KEEP_LOADED)) {
			return;
		}
		for (long chunk : saved.values()) {
			level.getChunkSource().addTicketWithRadius(TICKET, new ChunkPos((int) (chunk >> 32), (int) (long) chunk), RADIUS);
		}
	}

	/** Called every tick by each engine on the server. */
	public static void tick(ServerLevel level, LocomotiveEntity engine) {
		if (engine.tickCount % REFRESH_TICKS != 0) {
			return;
		}
		// An engine out of fuel (or charge) can't go anywhere: it stops keeping land loaded.
		boolean keep = engine.isAutomatic() && !engine.isStalled() && level.getGameRules().get(KEEP_LOADED);
		ChunkPos chunk = ChunkPos.containing(engine.blockPosition());
		if (keep) {
			level.getChunkSource().addTicketWithRadius(TICKET, chunk, RADIUS);
			// A long train reaches past the engine's area: keep its far end going too.
			AbstractMinecart last = engine;
			for (int i = 0; i < 64; i++) {
				AbstractMinecart next = Couplings.followerOf(last);
				if (next == null) {
					break;
				}
				last = next;
			}
			ChunkPos rear = ChunkPos.containing(last.blockPosition());
			if (!rear.equals(chunk)) {
				level.getChunkSource().addTicketWithRadius(TICKET, rear, RADIUS);
			}
		}
		remember(level, engine, keep ? chunk : null);
	}

	/** An engine destroyed or removed for good (not just unloaded) is no longer remembered. */
	public static void onRemoved(net.minecraft.world.entity.Entity entity, ServerLevel level) {
		if (!(entity instanceof LocomotiveEntity engine)) {
			return;
		}
		net.minecraft.world.entity.Entity.RemovalReason reason = engine.getRemovalReason();
		if (reason == null || reason == net.minecraft.world.entity.Entity.RemovalReason.UNLOADED_TO_CHUNK
				|| reason == net.minecraft.world.entity.Entity.RemovalReason.UNLOADED_WITH_PLAYER) {
			return;
		}
		remember(level, engine, null);
	}

	private static void remember(ServerLevel level, LocomotiveEntity engine, ChunkPos chunk) {
		ServerLevel target = level;
		Map<String, Long> saved = ModAttachments.TRAIN_CHUNKS.get(target);
		String key = engine.getUUID().toString();
		Long now = saved == null ? null : saved.get(key);
		Long next = chunk == null ? null : ((long) chunk.x() << 32) | (chunk.z() & 0xFFFFFFFFL);
		if (now == null ? next == null : now.equals(next)) {
			return;
		}
		Map<String, Long> updated = saved == null ? new HashMap<>() : new HashMap<>(saved);
		if (next == null) {
			updated.remove(key);
		} else {
			updated.put(key, next);
		}
		if (updated.isEmpty()) {
			ModAttachments.TRAIN_CHUNKS.remove(target);
		} else {
			ModAttachments.TRAIN_CHUNKS.set(target, Map.copyOf(updated));
		}
	}
}
