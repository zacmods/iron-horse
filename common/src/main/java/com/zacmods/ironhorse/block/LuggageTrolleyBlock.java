package com.zacmods.ironhorse.block;

import net.minecraft.world.Container;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A station luggage trolley piled with trunks. It holds 9 stacks, like a dispenser. */
public class LuggageTrolleyBlock extends DecorativeFacingBlock implements EntityBlock {
	public LuggageTrolleyBlock(Properties properties) {
		super(properties, FacingShapes.of(1, 0, 3, 15, 12, 13), false);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new LuggageTrolleyBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MenuProvider trolley) {
			player.openMenu(trolley);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		// 1.21.1 block entities don't drop their own contents: the block does it here.
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof Container contents) {
			Containers.dropContents(level, pos, contents);
			level.updateNeighbourForOutputSignal(pos, this);
		}
		super.onRemove(state, level, pos, newState, movedByPiston);
	}
}
