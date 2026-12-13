package com.zacmods.ironhorse.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.zacmods.ironhorse.entity.LocomotiveEntity;
import com.zacmods.ironhorse.train.FreightActivity;

/**
 * A coaling stage: a timber stage beside the track with a chute over it. A steam or diesel
 * engine that stops under the chute is fuelled from the container behind the stage (or on top of
 * it), with whatever that engine can burn, until it's full or the store runs out. Automatic
 * trains wait while they're being fuelled. Redstone power pauses it; a comparator reads how full
 * the engine under the chute is.
 */
public class CoalingStageBlock extends PoweredFacingBlock {
	private static final int INTERVAL = 4;
	/** Items shovelled every {@link #INTERVAL} ticks. */
	private static final int ITEMS_PER_MOVE = 4;

	public CoalingStageBlock(Properties properties, Map<Direction, VoxelShape> shapes) {
		super(properties, shapes);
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
		level.updateNeighbourForOutputSignal(pos, this);
		if (state.getValue(POWERED)) {
			return;
		}
		LocomotiveEntity engine = engineUnderChute(level, pos, state);
		if (engine == null) {
			return;
		}
		Direction facing = state.getValue(FACING);
		Container store = HopperBlockEntity.getContainerAt(level, pos.relative(facing.getOpposite()));
		Direction face = facing;
		if (store == null) {
			store = HopperBlockEntity.getContainerAt(level, pos.above());
			face = Direction.DOWN;
		}
		if (store == null) {
			return;
		}
		int moved = 0;
		for (int slot = 0; slot < store.getContainerSize() && moved < ITEMS_PER_MOVE; slot++) {
			ItemStack stack = store.getItem(slot);
			if (stack.isEmpty()) {
				continue;
			}
			if (store instanceof WorldlyContainer worldly && !worldly.canTakeItemThroughFace(slot, stack, face)) {
				continue;
			}
			int value = engine.fuelValue(stack);
			while (value > 0 && moved < ITEMS_PER_MOVE && !stack.isEmpty() && engine.hasRoomFor(value)) {
				engine.addFuelUnits(value);
				store.removeItem(slot, 1);
				moved++;
				stack = store.getItem(slot);
			}
		}
		if (moved > 0) {
			store.setChanged();
			FreightActivity.markWorked(engine, level.getGameTime());
			if (level.getGameTime() % 16 == 0) {
				level.playSound(null, engine.getX(), engine.getY() + 1.0, engine.getZ(),
						SoundEvents.GRAVEL.breakSound().orElseThrow().value(), SoundSource.BLOCKS, 0.6F, 0.8F);
			}
		}
	}

	/** The stopped steam or diesel engine under the chute, if any. */
	public static LocomotiveEntity engineUnderChute(Level level, BlockPos pos, BlockState state) {
		return GoodsTransferBlock.stoppedUnder(level, pos.relative(state.getValue(FACING)), LocomotiveEntity.class,
				engine -> engine.getKind() != LocomotiveEntity.Kind.ELECTRIC);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	/** How full the engine under the chute is: 0 for none, 1 to 15 otherwise. */
	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		LocomotiveEntity engine = engineUnderChute(level, pos, state);
		if (engine == null) {
			return 0;
		}
		return 1 + Mth.floor(14.0 * engine.getFuel() / engine.getMaxFuel());
	}
}
