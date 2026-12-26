package com.zacmods.ironhorse.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The base of Iron Horse's blocks on Minecraft 1.20.1.
 *
 * <p>Newer Minecraft splits a right-click on a block into two steps: {@link #useItemOn} with the
 * item in hand, then (main hand only, if that step passes) {@link #useWithoutItem}. 1.20.1 has a
 * single {@code use} method, called for each hand in turn. This class runs the two steps from it the
 * way newer Minecraft does, so the blocks' code is the same on every version.
 */
public class ModBlock extends Block {
	public ModBlock(Properties properties) {
		super(properties);
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
		ItemInteractionResult withItem = this.useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit);
		if (withItem != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
			return withItem.result();
		}
		if (hand == InteractionHand.MAIN_HAND) {
			return this.useWithoutItem(state, level, pos, player, hit);
		}
		return InteractionResult.PASS;
	}

	/** Right-click with {@code stack} in {@code hand}. */
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hitResult) {
		return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	/** Right-click with the main hand, when {@link #useItemOn} did nothing. */
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		return InteractionResult.PASS;
	}
}
