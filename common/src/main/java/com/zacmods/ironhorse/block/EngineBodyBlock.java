package com.zacmods.ironhorse.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * A locomotive body: paintable, with a headlamp. {@link #HEADLAMP} is 0 when the lamp is off,
 * 1 when the front lamp is lit and 2 when the rear lamp is lit (diesel and electric engines
 * light whichever end is leading; the steam engine has a lamp at the front only). The lit lamp
 * is a separate glowing model drawn over the body, so paint and headlamp don't multiply models.
 */
public class EngineBodyBlock extends PaintableBodyBlock {
	public static final IntegerProperty HEADLAMP = IntegerProperty.create("headlamp", 0, 2);
	public static final int LAMP_OFF = 0;
	public static final int LAMP_FRONT = 1;
	public static final int LAMP_REAR = 2;

	public EngineBodyBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState().setValue(HEADLAMP, LAMP_OFF));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(HEADLAMP);
	}
}
