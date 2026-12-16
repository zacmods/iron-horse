package com.zacmods.ironhorse.block;

import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.zacmods.ironhorse.entity.LocomotiveEntity;

/**
 * A platform departure board. It watches the line by itself (no wiring) and shows the next train:
 * DUE with the seconds until it arrives, HERE while one stands at the platform (with the seconds
 * until an automatic train leaves), GONE just after one has left. A comparator reads it: 15 while
 * a train is at the platform, 10 while one is due, 5 just after one has left. LATE (comparator 1)
 * means an automatic train nearby has run out of fuel and is stuck.
 */
public class DepartureBoardBlock extends DecorativeFacingBlock {
	public static final int NONE = 0;
	public static final int DUE = 1;
	public static final int HERE = 2;
	public static final int GONE = 3;
	/** An automatic train near the board has run out of fuel and can't come. */
	public static final int LATE = 4;
	public static final IntegerProperty STATUS = IntegerProperty.create("status", 0, 4);
	public static final IntegerProperty TENS = IntegerProperty.create("tens", 0, 9);
	public static final IntegerProperty ONES = IntegerProperty.create("ones", 0, 9);

	private static final int INTERVAL = 10;
	/** How far away it notices trains coming. */
	private static final double WATCH_RANGE = 64.0;
	/** A train stopped this close counts as at the platform. */
	private static final double PLATFORM_RANGE = 7.0;
	/** A train leaving counts as just gone while it's this close. */
	private static final double GONE_RANGE = 20.0;
	private static final double MOVING = 0.02;

	public DepartureBoardBlock(Properties properties, Map<Direction, VoxelShape> shapes) {
		super(properties, shapes, false);
		this.registerDefaultState(this.defaultBlockState().setValue(STATUS, NONE).setValue(TENS, 0).setValue(ONES, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(STATUS, TENS, ONES);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!level.isClientSide() && !oldState.is(this)) {
			level.scheduleTick(pos, this, INTERVAL);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		level.scheduleTick(pos, this, INTERVAL);
		int[] reading = read(level, pos);
		int seconds = Math.clamp(reading[1], 0, 99);
		BlockState next = state.setValue(STATUS, reading[0]).setValue(TENS, seconds / 10).setValue(ONES, seconds % 10);
		if (next != state) {
			level.setBlock(pos, next, UPDATE_ALL);
		}
	}

	/** {status, seconds} for the trains around the board right now. */
	public static int[] read(Level level, BlockPos pos) {
		Vec3 here = Vec3.atCenterOf(pos);
		List<LocomotiveEntity> engines = level.getEntitiesOfClass(LocomotiveEntity.class,
				new AABB(pos).inflate(WATCH_RANGE, 8.0, WATCH_RANGE), LocomotiveEntity::isAlive);
		LocomotiveEntity atPlatform = null;
		double platformDistance = Double.MAX_VALUE;
		double soonest = Double.MAX_VALUE;
		boolean gone = false;
		boolean late = false;
		for (LocomotiveEntity engine : engines) {
			if (engine.isStalled()) {
				late = true;
				continue;
			}
			double dx = here.x - engine.getX();
			double dz = here.z - engine.getZ();
			double distance = Math.sqrt(dx * dx + dz * dz);
			Vec3 v = engine.getDeltaMovement();
			double speed = Math.sqrt(v.x * v.x + v.z * v.z);
			if (speed < MOVING) {
				if (distance <= PLATFORM_RANGE && distance < platformDistance) {
					atPlatform = engine;
					platformDistance = distance;
				}
			} else if (dx * v.x + dz * v.z > 0.0) {
				// Coming this way: seconds until it gets here at its present speed.
				soonest = Math.min(soonest, distance / (speed * 20.0));
			} else if (distance <= GONE_RANGE) {
				gone = true;
			}
		}
		if (atPlatform != null) {
			return new int[] {HERE, atPlatform.secondsToDeparture()};
		}
		if (soonest < Double.MAX_VALUE) {
			return new int[] {DUE, Mth.ceil(soonest)};
		}
		if (late) {
			return new int[] {LATE, 0};
		}
		return new int[] {gone ? GONE : NONE, 0};
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		return switch (state.getValue(STATUS)) {
			case HERE -> 15;
			case DUE -> 10;
			case GONE -> 5;
			case LATE -> 1;
			default -> 0;
		};
	}
}
