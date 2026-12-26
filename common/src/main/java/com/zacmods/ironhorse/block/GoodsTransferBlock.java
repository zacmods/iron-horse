package com.zacmods.ironhorse.block;

import net.minecraft.world.ItemInteractionResult;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;

import com.zacmods.ironhorse.train.LoaderSettings;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.zacmods.ironhorse.entity.FreightWagonEntity;
import com.zacmods.ironhorse.train.FreightActivity;

/**
 * Goods loader and unloader: a gantry beside the track with a chute over the rails. Place it
 * looking at the track. When a wagon with an inventory (goods wagons, vanilla chest and hopper
 * minecarts) stands under the chute, the loader fills it from the container behind or above the
 * gantry, and the unloader empties it into the container behind or below. They only work on a
 * stopped wagon; redstone power pauses them. A comparator reads how full the wagon under the
 * chute is.
 *
 * <p>Right-click with an item to move only that item (shown above the gantry); right-click with
 * an empty hand to move everything again. Sneak-click with an empty hand to make automatic
 * trains wait until the wagon is full (loader) or empty (unloader). Each chute tells
 * {@link FreightActivity} how it is getting on, so an automatic train can wait, edge forward to
 * bring the next wagon under the chute, or leave.
 */
public class GoodsTransferBlock extends PoweredFacingBlock {
	private static final int INTERVAL = 4;
	/** Items moved every {@link #INTERVAL} ticks: four a tick, so a stack of 64 takes 16 ticks. */
	private static final int ITEMS_PER_MOVE = 16;
	/** A wagon moving slower than this (blocks per tick) counts as stopped. */
	private static final double STOPPED = 0.03;

	private final boolean loading;

	public GoodsTransferBlock(Properties properties, Map<Direction, VoxelShape> shapes, boolean loading) {
		super(properties, shapes);
		this.loading = loading;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		// The chute reaches over the track the player is looking at.
		return super.getStateForPlacement(context).setValue(FACING, context.getHorizontalDirection());
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!level.isClientSide()) {
			level.scheduleTick(pos, this, INTERVAL);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		level.scheduleTick(pos, this, INTERVAL);
		AbstractMinecart wagon = wagonUnderChute(level, pos, state);
		updateComparators(level, pos, state, wagon);
		if (wagon == null || state.getValue(POWERED)) {
			return;
		}
		LoaderSettings.Settings settings = LoaderSettings.get(level, pos);
		Predicate<ItemStack> filter = settings::accepts;
		Direction facing = state.getValue(FACING);
		Container wagonStore = (Container) wagon;
		FreightActivity.Progress progress = FreightActivity.Progress.STUCK;
		if (this.loading) {
			// From the container behind the gantry, or the one on top of it.
			Container source = HopperBlockEntity.getContainerAt(level, pos.relative(facing.getOpposite()));
			Direction sourceFace = facing;
			if (source == null) {
				source = HopperBlockEntity.getContainerAt(level, pos.above());
				sourceFace = Direction.DOWN;
			}
			if (source != null && source != wagonStore) {
				if (move(source, sourceFace, wagonStore, null, filter) > 0) {
					progress = FreightActivity.Progress.WORKING;
				} else if (has(source, sourceFace, filter)) {
					progress = FreightActivity.Progress.DONE; // goods to hand but the wagon takes no more
				}
			}
		} else {
			// Into the container behind the gantry, or the one under it.
			Container target = HopperBlockEntity.getContainerAt(level, pos.relative(facing.getOpposite()));
			Direction targetFace = facing;
			if (target == null) {
				target = HopperBlockEntity.getContainerAt(level, pos.below());
				targetFace = Direction.UP;
			}
			if (!has(wagonStore, null, filter)) {
				progress = FreightActivity.Progress.DONE; // nothing (more) here for this chute
			} else if (target != null && target != wagonStore && move(wagonStore, null, target, targetFace, filter) > 0) {
				progress = FreightActivity.Progress.WORKING;
			}
		}
		long now = level.getGameTime();
		if (progress == FreightActivity.Progress.WORKING) {
			FreightActivity.markWorked(wagon, now);
		}
		FreightActivity.markVisit(wagon, pos.relative(facing), now, progress, settings.hold());
	}

	/** True if any slot of the container (seen from {@code face}) has goods the filter lets through. */
	private static boolean has(Container container, Direction face, Predicate<ItemStack> filter) {
		for (int slot : slotsOf(container, face)) {
			ItemStack stack = container.getItem(slot);
			if (!stack.isEmpty() && filter.test(stack)
					&& !(container instanceof WorldlyContainer worldly && face != null && !worldly.canTakeItemThroughFace(slot, stack, face))) {
				return true;
			}
		}
		return false;
	}

	/** Last comparator reading of each loader, so neighbours are only told when it changes. */
	private static final Map<Level, Map<Long, Integer>> LAST_READING = new WeakHashMap<>();

	private void updateComparators(ServerLevel level, BlockPos pos, BlockState state, AbstractMinecart wagon) {
		int reading = reading(wagon);
		Map<Long, Integer> readings = LAST_READING.computeIfAbsent(level, l -> new HashMap<>());
		Integer before = readings.put(pos.asLong(), reading);
		if (before == null || before != reading) {
			level.updateNeighbourForOutputSignal(pos, this);
		}
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hitResult) {
		if (stack.isEmpty()) {
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		}
		Direction face = hitResult.getDirection();
		if ((face == Direction.UP || face == state.getValue(FACING).getOpposite())
				&& stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof EntityBlock) {
			// A chest, barrel or hopper clicked onto the top or back of the gantry: that is where
			// its store goes, so put it there rather than making it the chute's filter.
			return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
		}
		if (level instanceof ServerLevel server) {
			LoaderSettings.Settings old = LoaderSettings.get(level, pos);
			LoaderSettings.set(server, pos, new LoaderSettings.Settings(stack.getItem(), old.hold()));
			player.displayClientMessage(Component.translatable("message.zacs_ironhorse.loader_filter", stack.getHoverName())
					.withStyle(ChatFormatting.AQUA), true);
			level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.5F, 1.2F);
		}
		return ItemInteractionResult.sidedSuccess(level.isClientSide());
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (level instanceof ServerLevel server) {
			LoaderSettings.Settings old = LoaderSettings.get(level, pos);
			String message;
			LoaderSettings.Settings next;
			if (player.isShiftKeyDown()) {
				next = new LoaderSettings.Settings(old.filter(), !old.hold());
				message = next.hold()
						? (this.loading ? "message.zacs_ironhorse.loader_hold_full" : "message.zacs_ironhorse.loader_hold_empty")
						: "message.zacs_ironhorse.loader_no_hold";
			} else {
				next = new LoaderSettings.Settings(null, old.hold());
				message = "message.zacs_ironhorse.loader_everything";
			}
			LoaderSettings.set(server, pos, next);
			player.displayClientMessage(Component.translatable(message).withStyle(ChatFormatting.AQUA), true);
			level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.5F, next.hold() ? 1.0F : 0.8F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
			this.removed(state, serverLevel, pos);
		}
		super.onRemove(state, level, pos, newState, movedByPiston);
	}

	/** The block has gone (replaced by another block, not just a new state of this one). */
	private void removed(BlockState state, ServerLevel level, BlockPos pos) {
		LoaderSettings.forget(level, pos);
		Map<Long, Integer> readings = LAST_READING.get(level);
		if (readings != null) {
			readings.remove(pos.asLong());
		}
	}

	/** The stopped wagon with an inventory nearest the point under the chute, if any. */
	public static AbstractMinecart wagonUnderChute(Level level, BlockPos pos, BlockState state) {
		Direction facing = state.getValue(FACING);
		return stoppedUnder(level, pos.relative(facing), facing, AbstractMinecart.class, cart -> cart instanceof Container);
	}

	/**
	 * How far a cart may stand out from the middle of the track block, across the line: room for
	 * a curve, but less than the block to the next track.
	 */
	private static final double MAX_OFF_LINE = 0.8;

	/**
	 * The stopped cart of the given kind nearest the middle of the track block {@code track}
	 * (within about a block and a half along the line), if any. {@code facing} points from the
	 * lineside block to that track block. Shared by every lineside block that works on a train
	 * standing next to it.
	 */
	public static <T extends AbstractMinecart> T stoppedUnder(Level level, BlockPos track, Direction facing, Class<T> type, Predicate<T> filter) {
		Vec3 centre = Vec3.atBottomCenterOf(track);
		AABB box = new AABB(track).inflate(1.0, 0.75, 1.0);
		List<T> carts = level.getEntitiesOfClass(type, box, cart -> {
			if (!cart.isAlive() || !filter.test(cart)) {
				return false;
			}
			// The block stands beside the line facing the track block, so the track runs across
			// that way. The box reaches a block further out too, which on a double track is the
			// other line: a cart there stands a whole block out, and belongs to that line.
			double out = (cart.getX() - centre.x) * facing.getStepX() + (cart.getZ() - centre.z) * facing.getStepZ();
			if (Math.abs(out) > MAX_OFF_LINE) {
				return false;
			}
			Vec3 v = cart.getDeltaMovement();
			return v.x * v.x + v.z * v.z < STOPPED * STOPPED;
		});
		return carts.stream().min(Comparator.comparingDouble(cart -> cart.position().distanceToSqr(centre))).orElse(null);
	}

	/** Moves up to {@link #ITEMS_PER_MOVE} items the filter lets through; returns how many. */
	static int move(Container from, Direction fromFace, Container to, Direction toFace, Predicate<ItemStack> filter) {
		int budget = ITEMS_PER_MOVE;
		int[] slots = slotsOf(from, fromFace);
		for (int slot : slots) {
			ItemStack stack = from.getItem(slot);
			if (stack.isEmpty() || !filter.test(stack)) {
				continue;
			}
			if (from instanceof WorldlyContainer worldly && !worldly.canTakeItemThroughFace(slot, stack, fromFace)) {
				continue;
			}
			// Note the count first: addItem shrinks the stack it's given (or puts that very stack
			// into the target) and returns what's left, so the copy can't be counted afterwards.
			int offered = Math.min(budget, stack.getCount());
			ItemStack rest = HopperBlockEntity.addItem(from, to, stack.copyWithCount(offered), toFace);
			int moved = offered - rest.getCount();
			if (moved > 0) {
				from.removeItem(slot, moved);
				budget -= moved;
				if (budget <= 0) {
					break;
				}
			}
		}
		int total = ITEMS_PER_MOVE - budget;
		if (total > 0) {
			from.setChanged();
			to.setChanged();
		}
		return total;
	}

	private static int[] slotsOf(Container container, Direction face) {
		if (container instanceof WorldlyContainer worldly && face != null) {
			return worldly.getSlotsForFace(face);
		}
		int[] slots = new int[container.getContainerSize()];
		for (int i = 0; i < slots.length; i++) {
			slots[i] = i;
		}
		return slots;
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	/** How full the wagon under the chute is, like a comparator reading a chest. */
	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return reading(wagonUnderChute(level, pos, state));
	}

	private static int reading(AbstractMinecart wagon) {
		if (wagon == null) {
			return 0;
		}
		float fill = FreightWagonEntity.fillFraction((Container) wagon);
		return fill <= 0.0F ? 0 : Mth.floor(fill * 14.0F) + 1;
	}

	public boolean isLoader() {
		return this.loading;
	}
}
