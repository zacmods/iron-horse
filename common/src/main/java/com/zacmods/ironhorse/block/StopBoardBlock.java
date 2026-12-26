package com.zacmods.ironhorse.block;

import net.minecraft.util.Mth;

import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A station stop board. A train passing it brakes to a stop; powered, it shows GO and trains run
 * through. It belongs to the track nearest to it, so trains on the next track don't stop. Sneak-
 * click it with an empty hand to make it one-way: then only trains heading the way you were
 * looking stop, and the board turns to face them. Right-click it with an empty hand to set how
 * long automatic trains wait there: 5, 8 (the default), 10, 15, 20, 30, 45 or 60 seconds.
 */
public class StopBoardBlock extends PoweredFacingBlock {
	public static final BooleanProperty ONE_WAY = BooleanProperty.create("one_way");
	/** How long automatic trains wait here: an index into {@link #WAIT_SECONDS}. */
	public static final IntegerProperty WAIT = IntegerProperty.create("wait", 0, 7);
	private static final int[] WAIT_SECONDS = {5, 8, 10, 15, 20, 30, 45, 60};
	/** 8 seconds, as before boards could be set. */
	private static final int DEFAULT_WAIT = 1;

	public StopBoardBlock(Properties properties, Map<Direction, VoxelShape> shapes) {
		super(properties, shapes);
		this.registerDefaultState(this.defaultBlockState().setValue(ONE_WAY, false).setValue(WAIT, DEFAULT_WAIT));
	}

	/** Seconds an automatic train waits at a board in this state. */
	public static int waitSeconds(BlockState state) {
		return WAIT_SECONDS[Mth.clamp(state.getValue(WAIT), 0, WAIT_SECONDS.length - 1)];
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(ONE_WAY, WAIT);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return super.getStateForPlacement(context).setValue(ONE_WAY, false);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!player.isShiftKeyDown()) {
			if (!player.getMainHandItem().isEmpty()) {
				return InteractionResult.PASS;
			}
			if (!level.isClientSide()) {
				BlockState next = state.cycle(WAIT);
				level.setBlock(pos, next, UPDATE_ALL);
				player.displayClientMessage(Component.translatable("message.zacs_ironhorse.stop_board_wait", waitSeconds(next))
						.withStyle(ChatFormatting.AQUA), true);
				level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.5F, 1.2F);
			}
			return InteractionResult.SUCCESS;
		}
		if (!level.isClientSide()) {
			BlockState next;
			Component message;
			if (state.getValue(ONE_WAY)) {
				next = state.setValue(ONE_WAY, false);
				message = Component.translatable("message.zacs_ironhorse.stop_board_both_ways");
			} else {
				// Trains heading the way the player looks stop here; the board faces them.
				Direction heading = player.getDirection();
				next = state.setValue(ONE_WAY, true).setValue(FACING, heading.getOpposite());
				message = Component.translatable("message.zacs_ironhorse.stop_board_one_way",
						Component.translatable("direction.zacs_ironhorse." + heading.getSerializedName()));
			}
			level.setBlock(pos, next, UPDATE_ALL);
			player.displayClientMessage(message.copy().withStyle(ChatFormatting.AQUA), true);
			level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.5F, 1.0F);
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Whether the board at {@code pos} stops an engine at {@code engine} moving along
	 * ({@code ux}, {@code uz}). The board belongs to the nearest track: if another rail is
	 * clearly closer to the board than this engine's line, the board isn't for this train. A
	 * one-way board only stops trains coming towards its front.
	 */
	public static boolean appliesTo(Level level, BlockPos pos, BlockState state, Vec3 engine, double ux, double uz) {
		if (state.getValue(ONE_WAY)) {
			Direction facing = state.getValue(FACING);
			if (facing.getStepX() * ux + facing.getStepZ() * uz > -0.5) {
				return false;
			}
		}
		double rx = pos.getX() + 0.5 - engine.x;
		double rz = pos.getZ() + 0.5 - engine.z;
		double lateral = Math.abs(rx * -uz + rz * ux);
		double nearestRail = Double.MAX_VALUE;
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				for (int dy = -1; dy <= 1; dy++) {
					at.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
					if (level.getBlockState(at).is(BlockTags.RAILS)) {
						nearestRail = Math.min(nearestRail, Math.sqrt(dx * dx + dz * dz));
					}
				}
			}
		}
		return lateral <= nearestRail + 0.6;
	}
}
