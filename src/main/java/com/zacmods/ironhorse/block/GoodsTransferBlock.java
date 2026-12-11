package com.zacmods.ironhorse.block;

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
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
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
		level.updateNeighbourForOutputSignal(pos, this);
		if (wagon == null || state.getValue(POWERED)) {
			return;
		}
		Direction facing = state.getValue(FACING);
		Container wagonStore = (Container) wagon;
		int moved = 0;
		if (this.loading) {
			// From the container behind the gantry, or the one on top of it.
			Container source = HopperBlockEntity.getContainerAt(level, pos.relative(facing.getOpposite()));
			Direction sourceFace = facing;
			if (source == null) {
				source = HopperBlockEntity.getContainerAt(level, pos.above());
				sourceFace = Direction.DOWN;
			}
			if (source != null && source != wagonStore) {
				moved = move(source, sourceFace, wagonStore, null);
			}
		} else {
			// Into the container behind the gantry, or the one under it.
			Container target = HopperBlockEntity.getContainerAt(level, pos.relative(facing.getOpposite()));
			Direction targetFace = facing;
			if (target == null) {
				target = HopperBlockEntity.getContainerAt(level, pos.below());
				targetFace = Direction.UP;
			}
			if (target != null && target != wagonStore) {
				moved = move(wagonStore, null, target, targetFace);
			}
		}
		if (moved > 0) {
			FreightActivity.markWorked(wagon, level.getGameTime());
		}
	}

	/** The stopped wagon with an inventory nearest the point under the chute, if any. */
	public static AbstractMinecart wagonUnderChute(Level level, BlockPos pos, BlockState state) {
		return stoppedUnder(level, pos.relative(state.getValue(FACING)), AbstractMinecart.class, cart -> cart instanceof Container);
	}

	/**
	 * The stopped cart of the given kind nearest the middle of the track block {@code track}
	 * (within about a block and a half along the line), if any. Shared by every lineside block
	 * that works on a train standing next to it.
	 */
	public static <T extends AbstractMinecart> T stoppedUnder(Level level, BlockPos track, Class<T> type, Predicate<T> filter) {
		Vec3 centre = Vec3.atBottomCenterOf(track);
		AABB box = new AABB(track).inflate(1.0, 0.75, 1.0);
		List<T> carts = level.getEntitiesOfClass(type, box, cart -> {
			if (!cart.isAlive() || !filter.test(cart)) {
				return false;
			}
			Vec3 v = cart.getDeltaMovement();
			return v.x * v.x + v.z * v.z < STOPPED * STOPPED;
		});
		return carts.stream().min(Comparator.comparingDouble(cart -> cart.position().distanceToSqr(centre))).orElse(null);
	}

	/** Moves up to {@link #ITEMS_PER_MOVE} items from one container to the other; returns how many. */
	static int move(Container from, Direction fromFace, Container to, Direction toFace) {
		int budget = ITEMS_PER_MOVE;
		int[] slots = slotsOf(from, fromFace);
		for (int slot : slots) {
			ItemStack stack = from.getItem(slot);
			if (stack.isEmpty()) {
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
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		AbstractMinecart wagon = wagonUnderChute(level, pos, state);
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
