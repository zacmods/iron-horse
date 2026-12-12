package com.zacmods.ironhorse.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Milk churns: one to four in a block. Place more on the same spot to add another. */
public class MilkChurnsBlock extends Block {
	public static final IntegerProperty CHURNS = IntegerProperty.create("churns", 1, 4);
	private static final VoxelShape[] SHAPES = {
			Block.box(5, 0, 5, 11, 12, 11),
			Block.box(2, 0, 4, 14, 12, 12),
			Block.box(2, 0, 2, 14, 12, 14),
			Block.box(1, 0, 1, 15, 12, 15)};

	public MilkChurnsBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState().setValue(CHURNS, 1));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(CHURNS);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockState there = context.getLevel().getBlockState(context.getClickedPos());
		if (there.is(this)) {
			return there.setValue(CHURNS, Math.min(4, there.getValue(CHURNS) + 1));
		}
		return this.defaultBlockState();
	}

	@Override
	protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
		return !context.isSecondaryUseActive() && context.getItemInHand().is(this.asItem()) && state.getValue(CHURNS) < 4
				|| super.canBeReplaced(state, context);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES[state.getValue(CHURNS) - 1];
	}
}
