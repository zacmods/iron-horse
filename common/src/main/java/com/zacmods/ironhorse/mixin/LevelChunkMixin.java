package com.zacmods.ironhorse.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import com.zacmods.ironhorse.block.CleansUpWhenRemoved;

/** Lets the mod's blocks clean up after themselves when a command replaces them (1.21.5 only). */
@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {
	@Inject(method = "setBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Lnet/minecraft/world/level/block/state/BlockState;",
			at = @At("RETURN"))
	private void zacs_ironhorse$cleanUpReplaced(BlockPos pos, BlockState state, int flags, CallbackInfoReturnable<BlockState> cir) {
		BlockState old = cir.getReturnValue();
		if (old == null || !(old.getBlock() instanceof CleansUpWhenRemoved) || state.is(old.getBlock())) {
			return;
		}
		// With either of the first two, vanilla has already called it. The last one is a command's
		// "strict" mode, which asks for no side effects.
		int skip = Block.UPDATE_NEIGHBORS | Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_SKIP_ON_PLACE;
		if ((flags & skip) == 0 && ((LevelChunk) (Object) this).getLevel() instanceof ServerLevel level) {
			old.affectNeighborsAfterRemoval(level, pos, false);
		}
	}
}
