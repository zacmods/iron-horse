package com.zacmods.ironhorse.train;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import com.zacmods.ironhorse.block.LeverFrameBlock;
import com.zacmods.ironhorse.block.PointsLeverBlock;
import com.zacmods.ironhorse.block.PoweredFacingBlock;
import com.zacmods.ironhorse.block.RailwaySignalBlock;
import com.zacmods.ironhorse.registry.ModAttachments;
import com.zacmods.ironhorse.registry.ModBlocks;
import com.zacmods.ironhorse.registry.ModItems;

/**
 * Links between lever frame levers and the signals and points they work. Kept in the frame's
 * chunk (saved with the world): for each frame, the target of each of its four levers.
 *
 * <p>To link: click a lever with the Train Coupler, then click a railway signal or points lever
 * within {@link #RANGE} blocks. Sneak-click a lever with the coupler to unlink it.
 */
public final class LeverLinks {
	public static final int RANGE = 64;
	private static final long NONE = Long.MIN_VALUE;

	private record Picked(ResourceKey<Level> dimension, BlockPos frame, int lever) {
	}

	/** The lever each player has picked with the coupler and not yet linked. */
	private static final Map<UUID, Picked> PICKED = new HashMap<>();

	private LeverLinks() {
	}

	public static void init() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (!stack.is(ModItems.COUPLER) || player.isSpectator()) {
				return InteractionResult.PASS;
			}
			BlockPos pos = hit.getBlockPos();
			BlockState state = level.getBlockState(pos);
			boolean frame = state.is(ModBlocks.LEVER_FRAME);
			if (!frame && !isTarget(state)) {
				return InteractionResult.PASS;
			}
			if (level.isClientSide()) {
				return InteractionResult.SUCCESS;
			}
			if (frame) {
				int lever = LeverFrameBlock.leverAt(state, pos, hit.getLocation());
				if (player.isShiftKeyDown()) {
					link(level, pos, lever, null);
					PICKED.remove(player.getUUID());
					tell(player, "message.zacs_ironhorse.lever_unlinked", ChatFormatting.YELLOW, lever + 1);
				} else {
					PICKED.put(player.getUUID(), new Picked(level.dimension(), pos.immutable(), lever));
					tell(player, "message.zacs_ironhorse.lever_picked", ChatFormatting.GOLD, lever + 1);
				}
				return InteractionResult.SUCCESS;
			}
			Picked picked = PICKED.get(player.getUUID());
			if (picked == null || picked.dimension() != level.dimension()) {
				tell(player, "message.zacs_ironhorse.lever_pick_first", ChatFormatting.YELLOW);
			} else if (!level.getBlockState(picked.frame()).is(ModBlocks.LEVER_FRAME)) {
				PICKED.remove(player.getUUID());
				tell(player, "message.zacs_ironhorse.lever_frame_gone", ChatFormatting.YELLOW);
			} else if (picked.frame().distSqr(pos) > (double) RANGE * RANGE) {
				tell(player, "message.zacs_ironhorse.lever_too_far", ChatFormatting.YELLOW);
			} else {
				PICKED.remove(player.getUUID());
				link(level, picked.frame(), picked.lever(), pos);
				tell(player, state.is(ModBlocks.POINTS_LEVER) ? "message.zacs_ironhorse.lever_linked_points"
						: "message.zacs_ironhorse.lever_linked_signal", ChatFormatting.GREEN, picked.lever() + 1);
			}
			return InteractionResult.SUCCESS;
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> PICKED.remove(handler.player.getUUID()));
	}

	private static boolean isTarget(BlockState state) {
		return state.is(ModBlocks.RAILWAY_SIGNAL) || state.is(ModBlocks.POINTS_LEVER);
	}

	private static void tell(Player player, String key, ChatFormatting colour, Object... args) {
		player.sendOverlayMessage(Component.translatable(key, args).withStyle(colour));
	}

	// ---------------------------------------------------------------- storage

	private static AttachmentTarget chunk(Level level, BlockPos pos) {
		LevelChunk chunk = level.getChunkAt(pos);
		return (AttachmentTarget) (Object) chunk;
	}

	private static String key(BlockPos frame) {
		return Long.toString(frame.asLong());
	}

	/** The block each lever of a frame works, or null for an unlinked lever. Always four entries. */
	public static List<BlockPos> targets(Level level, BlockPos frame) {
		Map<String, List<Long>> all = chunk(level, frame).getAttached(ModAttachments.LEVER_LINKS);
		List<Long> stored = all == null ? null : all.get(key(frame));
		List<BlockPos> out = new ArrayList<>();
		for (int i = 0; i < LeverFrameBlock.COUNT; i++) {
			long packed = stored == null || i >= stored.size() ? NONE : stored.get(i);
			out.add(packed == NONE ? null : BlockPos.of(packed));
		}
		return out;
	}

	/**
	 * Links a lever to a target (or unlinks it, with null) and sets the target to match the
	 * lever. Public for the in-game test.
	 */
	public static void link(Level level, BlockPos frame, int lever, BlockPos target) {
		List<BlockPos> targets = targets(level, frame);
		BlockPos old = targets.get(lever);
		targets.set(lever, target == null ? null : target.immutable());
		store(level, frame, targets);
		if (old != null && !old.equals(target)) {
			release(level, old);
		}
		BlockState frameState = level.getBlockState(frame);
		if (target != null && frameState.is(ModBlocks.LEVER_FRAME)) {
			work(level, frame, lever, frameState.getValue(LeverFrameBlock.LEVERS[lever]), null);
		}
	}

	private static void store(Level level, BlockPos frame, List<BlockPos> targets) {
		AttachmentTarget chunk = chunk(level, frame);
		Map<String, List<Long>> all = chunk.getAttached(ModAttachments.LEVER_LINKS);
		Map<String, List<Long>> next = all == null ? new HashMap<>() : new HashMap<>(all);
		boolean any = false;
		List<Long> packed = new ArrayList<>();
		for (BlockPos target : targets) {
			packed.add(target == null ? NONE : target.asLong());
			any |= target != null;
		}
		if (any) {
			next.put(key(frame), List.copyOf(packed));
		} else {
			next.remove(key(frame));
		}
		if (next.isEmpty()) {
			chunk.removeAttached(ModAttachments.LEVER_LINKS);
		} else {
			chunk.setAttached(ModAttachments.LEVER_LINKS, Map.copyOf(next));
		}
		level.getChunkAt(frame).markUnsaved();
	}

	/** The frame has gone: forget its links and let its signals go back to red. */
	public static void forget(Level level, BlockPos frame) {
		List<BlockPos> targets = targets(level, frame);
		List<BlockPos> none = new ArrayList<>();
		for (int i = 0; i < LeverFrameBlock.COUNT; i++) {
			none.add(null);
		}
		store(level, frame, none);
		for (BlockPos target : targets) {
			if (target != null) {
				release(level, target);
			}
		}
	}

	/** A signal no longer worked by a lever goes back to what redstone says. */
	private static void release(Level level, BlockPos target) {
		if (level.isLoaded(target)) {
			BlockState state = level.getBlockState(target);
			if (state.is(ModBlocks.RAILWAY_SIGNAL)) {
				RailwaySignalBlock.setLever(level, target, state, false);
			}
		}
	}

	/** Sets the signal or points linked to a lever to match it; player may be null. */
	public static void work(Level level, BlockPos frame, int lever, boolean pulled, Player player) {
		BlockPos target = targets(level, frame).get(lever);
		if (target == null) {
			if (player != null) {
				tell(player, "message.zacs_ironhorse.lever_not_linked", ChatFormatting.YELLOW, lever + 1);
			}
			return;
		}
		if (!level.isLoaded(target)) {
			return;
		}
		BlockState state = level.getBlockState(target);
		if (state.is(ModBlocks.POINTS_LEVER)) {
			if (state.getValue(PoweredFacingBlock.POWERED) != pulled) {
				PointsLeverBlock.pull(level, target, state);
			}
		} else if (state.is(ModBlocks.RAILWAY_SIGNAL)) {
			RailwaySignalBlock.setLever(level, target, state, pulled);
		} else if (player != null) {
			tell(player, "message.zacs_ironhorse.lever_target_gone", ChatFormatting.YELLOW, lever + 1);
		}
	}
}
