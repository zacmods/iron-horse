package com.zacmods.ironhorse.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.zacmods.ironhorse.train.TelegraphWires;

/**
 * The top of a telegraph pole: a crossarm with four insulators. Wires string themselves to the
 * next pole top along the line, up to 12 blocks away. AXIS is the way the line runs.
 */
public class TelegraphPoleTopBlock extends Block {
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

	private static final VoxelShape POLE = Block.box(6.5, 0, 6.5, 9.5, 12, 9.5);
	private static final VoxelShape ALONG_X = Shapes.or(POLE, Block.box(7, 8, 0, 9, 12, 16));
	private static final VoxelShape ALONG_Z = Shapes.or(POLE, Block.box(0, 8, 7, 16, 12, 9));

	public TelegraphPoleTopBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState().setValue(AXIS, Direction.Axis.X));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS);
	}

	/** Lines up with a pole top already in range; otherwise runs the way the player looks. */
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction.Axis look = context.getHorizontalDirection().getAxis();
		Direction.Axis other = look == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		for (Direction.Axis axis : new Direction.Axis[] {look, other}) {
			if (TelegraphWires.next(level, pos, axis, 1) != null || TelegraphWires.next(level, pos, axis, -1) != null) {
				return this.defaultBlockState().setValue(AXIS, axis);
			}
		}
		return this.defaultBlockState().setValue(AXIS, look);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (level instanceof ServerLevel server && !oldState.is(this)) {
			TelegraphWires.onPlaced(server, pos, state.getValue(AXIS));
		}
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
		TelegraphWires.onRemoved(level, pos, state.getValue(AXIS));
	}
}
