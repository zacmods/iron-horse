package com.zacmods.ironhorse.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * A vehicle body that can be repainted with dye. {@link #PAINT} 0 is the original livery;
 * 1 to 16 are the dye colours in vanilla order (white, orange, ... black), each with its own
 * recoloured model.
 */
public class PaintableBodyBlock extends LocomotiveBodyBlock {
	public static final IntegerProperty PAINT = IntegerProperty.create("paint", 0, 16);

	public PaintableBodyBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState().setValue(PAINT, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(PAINT);
	}
}
