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

/** A cast-iron mile post. Right-click to count its number up (0 to 99); sneak-click to count down. */
public class MilePostBlock extends DecorativeFacingBlock {
	public static final IntegerProperty TENS = IntegerProperty.create("tens", 0, 9);
	public static final IntegerProperty ONES = IntegerProperty.create("ones", 0, 9);

	public MilePostBlock(Properties properties, Map<Direction, VoxelShape> shapes) {
		super(properties, shapes, false);
		this.registerDefaultState(this.defaultBlockState().setValue(TENS, 0).setValue(ONES, 1));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(TENS, ONES);
	}

	public static int number(BlockState state) {
		return state.getValue(TENS) * 10 + state.getValue(ONES);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!level.isClientSide()) {
			int n = (number(state) + (player.isShiftKeyDown() ? 99 : 1)) % 100;
			level.setBlock(pos, state.setValue(TENS, n / 10).setValue(ONES, n % 10), Block.UPDATE_ALL);
			level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.5F, 1.4F);
		}
		return InteractionResult.SUCCESS;
	}
}
