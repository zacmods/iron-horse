package com.zacmods.ironhorse.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import com.zacmods.ironhorse.train.StationNames;

/**
 * A station's enamel running-in board, three blocks wide on two posts. It shows the name it was
 * given in an anvil before placing, or the name on a name tag it is clicked with.
 */
public class StationNameSignBlock extends DecorativeFacingBlock {
	public StationNameSignBlock(Properties properties) {
		super(properties, FacingShapes.of(0, 0, 7, 16, 28, 10.5), false);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (level instanceof ServerLevel server && !oldState.is(this)) {
			StationNames.show(server, pos);
		}
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		Component name = stack.get(DataComponents.CUSTOM_NAME);
		if (level instanceof ServerLevel server && name != null) {
			StationNames.setName(server, pos, name.getString());
		}
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hitResult) {
		Component name = stack.get(DataComponents.CUSTOM_NAME);
		if (!stack.is(Items.NAME_TAG) || name == null) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (level instanceof ServerLevel server) {
			StationNames.setName(server, pos, name.getString());
			level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.5F, 1.0F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		StationNames.forget(level, pos);
	}
}
