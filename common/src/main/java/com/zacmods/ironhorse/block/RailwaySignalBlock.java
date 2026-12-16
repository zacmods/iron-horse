package com.zacmods.ironhorse.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A railway signal: red unless it is cleared, green when it is. Redstone clears it, and so
 * does a lever on a lever frame that it is linked to: either one is enough.
 */
public class RailwaySignalBlock extends PoweredFacingBlock {
	/** True while a linked lever frame lever is pulled for this signal. */
	public static final BooleanProperty LEVER = BooleanProperty.create("lever");

	public RailwaySignalBlock(Properties properties, Map<Direction, VoxelShape> shapes) {
		super(properties, shapes);
		this.registerDefaultState(this.defaultBlockState().setValue(LEVER, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LEVER);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return super.getStateForPlacement(context).setValue(LEVER, false);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
		if (level.isClientSide()) {
			return;
		}
		boolean clear = level.hasNeighborSignal(pos) || state.getValue(LEVER);
		if (clear != state.getValue(POWERED)) {
			level.setBlock(pos, state.setValue(POWERED, clear), Block.UPDATE_CLIENTS);
		}
	}

	/** Sets whether a lever frame is holding this signal clear. */
	public static void setLever(Level level, BlockPos pos, BlockState state, boolean pulled) {
		BlockState next = state.setValue(LEVER, pulled).setValue(POWERED, pulled || level.hasNeighborSignal(pos));
		if (next != state) {
			level.setBlock(pos, next, Block.UPDATE_ALL);
		}
	}
}
