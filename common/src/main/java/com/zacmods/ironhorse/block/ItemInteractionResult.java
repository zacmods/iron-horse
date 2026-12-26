package com.zacmods.ironhorse.block;

import net.minecraft.world.InteractionResult;

/**
 * The result of right-clicking a block with an item, as newer Minecraft has it (1.20.1 has no such
 * type). See {@link ModBlock}.
 */
public enum ItemInteractionResult {
	SUCCESS,
	CONSUME,
	CONSUME_PARTIAL,
	/** Nothing happened with the item: go on to the block's own right-click ({@link ModBlock#useWithoutItem}). */
	PASS_TO_DEFAULT_BLOCK_INTERACTION,
	/** Nothing happened, and the block's own right-click is skipped too. */
	SKIP_DEFAULT_BLOCK_INTERACTION,
	FAIL;

	public InteractionResult result() {
		return switch (this) {
			case SUCCESS -> InteractionResult.SUCCESS;
			case CONSUME -> InteractionResult.CONSUME;
			case CONSUME_PARTIAL -> InteractionResult.CONSUME_PARTIAL;
			case FAIL -> InteractionResult.FAIL;
			default -> InteractionResult.PASS;
		};
	}

	/** SUCCESS on the client (the hand swings), CONSUME on the server. */
	public static ItemInteractionResult sidedSuccess(boolean clientSide) {
		return clientSide ? SUCCESS : CONSUME;
	}
}
