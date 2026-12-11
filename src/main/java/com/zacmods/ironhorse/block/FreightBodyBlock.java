package com.zacmods.ironhorse.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * The look of a freight wagon, drawn inside the minecart like the other bodies. {@link #LOAD}
 * picks the model: how full an open wagon or container flat is, or whether a box van's doors
 * are open.
 */
public class FreightBodyBlock extends LocomotiveBodyBlock {
	public static final IntegerProperty LOAD = IntegerProperty.create("load", 0, 4);

	public FreightBodyBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState().setValue(LOAD, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LOAD);
	}
}
