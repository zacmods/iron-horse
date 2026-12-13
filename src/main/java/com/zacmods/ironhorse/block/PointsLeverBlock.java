package com.zacmods.ironhorse.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A ground-frame lever for switching points. Place it next to a junction rail (a rail where a
 * branch joins) and pull it: it powers the rail, which makes vanilla switch the junction from
 * one route to the other. The target disc on top shows green for the normal route and yellow
 * for the branch.
 */
public class PointsLeverBlock extends PoweredFacingBlock {
	private static final int UPDATE_ALL = 3;

	public PointsLeverBlock(Properties properties, Map<Direction, net.minecraft.world.phys.shapes.VoxelShape> shapes) {
		super(properties, shapes);
	}

	/** Pulls the lever over. Public so the in-game test can work it without a player. */
	public static void pull(Level level, BlockPos pos, BlockState state) {
		BlockState next = state.setValue(POWERED, !state.getValue(POWERED));
		level.setBlock(pos, next, UPDATE_ALL);
		level.updateNeighborsAt(pos, next.getBlock());
		level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
				SoundEvents.CHAIN.placeSound().orElseThrow().value(), SoundSource.BLOCKS, 0.8F, next.getValue(POWERED) ? 1.1F : 0.9F);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!level.isClientSide()) {
			pull(level, pos, state);
		}
		return InteractionResult.SUCCESS;
	}

	// The lever is the power source; it doesn't react to redstone around it.
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
			net.minecraft.world.level.redstone.Orientation orientation, boolean movedByPiston) {
	}

	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return state.getValue(POWERED) ? 15 : 0;
	}

	@Override
	public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}
}
