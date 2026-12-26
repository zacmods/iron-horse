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

import com.zacmods.ironhorse.entity.TenderWagonEntity;
import com.zacmods.ironhorse.train.Couplings;
import net.minecraft.world.item.Items;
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
		LocomotiveEntity engine = engineUnderChute(level, pos, state);
		if (engine == null) {
			// No engine here: top up a coal wagon standing under the chute instead.
			this.fillTender(level, pos, state, store, face);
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
		if (moved == 0) {
			// The engine is full (or burns none of this): top up a coal wagon under the chute.
			this.fillTender(level, pos, state, store, face);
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

	/**
	 * Fills a stopped coal wagon under the chute with what the engine in front of it burns (coal,
	 * charcoal and coal blocks if it has no engine yet).
	 */
	private void fillTender(ServerLevel level, BlockPos pos, BlockState state, Container store, Direction face) {
		Direction facing = state.getValue(FACING);
		TenderWagonEntity tender = GoodsTransferBlock.stoppedUnder(level, pos.relative(facing), facing, TenderWagonEntity.class, t -> true);
		if (tender == null) {
			return;
		}
		LocomotiveEntity engine = Couplings.leaderOf(tender) instanceof LocomotiveEntity in ? in : null;
		java.util.function.Predicate<ItemStack> burns = engine != null
				? stack -> engine.fuelValue(stack) > 0
				: stack -> stack.is(Items.COAL) || stack.is(Items.CHARCOAL) || stack.is(Items.COAL_BLOCK);
		if (GoodsTransferBlock.move(store, face, tender, null, burns) > 0) {
			FreightActivity.markWorked(tender, level.getGameTime());
		}
	}

	/** The stopped steam or diesel engine under the chute, if any. */
	public static LocomotiveEntity engineUnderChute(Level level, BlockPos pos, BlockState state) {
		Direction facing = state.getValue(FACING);
		return GoodsTransferBlock.stoppedUnder(level, pos.relative(facing), facing, LocomotiveEntity.class,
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
