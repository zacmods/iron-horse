package com.zacmods.ironhorse.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A square of platform canopy roof. Squares placed side by side join into one roof, with the
 * dagger-board valance hanging along every edge that has no more canopy beyond it.
 */
public class PlatformCanopyBlock extends Block {
	/** True where that side is an open edge, so it gets a valance. */
	public static final BooleanProperty NORTH = BooleanProperty.create("north");
	public static final BooleanProperty EAST = BooleanProperty.create("east");
	public static final BooleanProperty SOUTH = BooleanProperty.create("south");
	public static final BooleanProperty WEST = BooleanProperty.create("west");
	// The roof is at the bottom of its block so it rests on columns below; the valance hangs under it.
	private static final VoxelShape ROOF = Block.box(0, 0, 0, 16, 3, 16);

	public PlatformCanopyBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState()
				.setValue(NORTH, true).setValue(EAST, true).setValue(SOUTH, true).setValue(WEST, true));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(NORTH, EAST, SOUTH, WEST);
	}

	public static BooleanProperty edge(Direction side) {
		return switch (side) {
			case NORTH -> NORTH;
			case EAST -> EAST;
			case SOUTH -> SOUTH;
			default -> WEST;
		};
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState state = this.defaultBlockState();
		for (Direction side : new Direction[] {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
			state = state.setValue(edge(side), !context.getLevel().getBlockState(context.getClickedPos().relative(side)).is(this));
		}
		return state;
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side,
			BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
		if (side.getAxis().isHorizontal()) {
			return state.setValue(edge(side), !neighbour.is(this));
		}
		return state;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return ROOF;
	}
}
