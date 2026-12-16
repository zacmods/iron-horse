package com.zacmods.ironhorse.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A stone bridge pier: stack them up from the valley floor to hold up a girder bridge. */
public class BridgePierBlock extends Block {
	private static final VoxelShape SHAPE = Shapes.or(Block.box(3, 0, 3, 13, 16, 13), Block.box(1, 13, 1, 15, 16, 15));

	public BridgePierBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}
}
