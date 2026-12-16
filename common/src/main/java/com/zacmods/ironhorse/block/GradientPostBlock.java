package com.zacmods.ironhorse.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A gradient post with two arms, one for each direction along the line. Each arm shows L (level)
 * or 1 in 50, 100, 200 or 330, tilted up or down. Right-click an arm for the next setting,
 * sneak-click for the one before.
 */
public class GradientPostBlock extends DecorativeFacingBlock {
	/** 0 = level; then 50 up, 50 down, 100 up, 100 down, 200 up, 200 down, 330 up, 330 down. */
	public static final int SETTINGS = 9;
	public static final IntegerProperty LEFT = IntegerProperty.create("left", 0, SETTINGS - 1);
	public static final IntegerProperty RIGHT = IntegerProperty.create("right", 0, SETTINGS - 1);

	public GradientPostBlock(Properties properties, Map<Direction, VoxelShape> shapes) {
		super(properties, shapes, false);
		this.registerDefaultState(this.defaultBlockState().setValue(LEFT, 0).setValue(RIGHT, 3));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(LEFT, RIGHT);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!level.isClientSide()) {
			// seen from the front, the left arm is at the higher model X
			IntegerProperty arm = BlockLocal.modelX(state.getValue(FACING), pos, hitResult.getLocation()) >= 8.0 ? LEFT : RIGHT;
			int next = (state.getValue(arm) + (player.isShiftKeyDown() ? SETTINGS - 1 : 1)) % SETTINGS;
			level.setBlock(pos, state.setValue(arm, next), Block.UPDATE_ALL);
			level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.5F, 1.2F);
		}
		return InteractionResult.SUCCESS;
	}
}
