package com.zacmods.ironhorse.block;

import java.util.Map;


import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.zacmods.ironhorse.train.LeverLinks;

/**
 * A signal box lever frame with four levers. Each lever can be linked (with the Train Coupler)
 * to a railway signal or a points lever up to 64 blocks away; pulling the lever clears the
 * signal or switches the points, with no redstone to run.
 */
public class LeverFrameBlock extends Block {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final int COUNT = 4;
	/** Lever 1 is on the left as you face the frame. True = pulled (reversed). */
	public static final BooleanProperty[] LEVERS = {
			BooleanProperty.create("lever_1"), BooleanProperty.create("lever_2"),
			BooleanProperty.create("lever_3"), BooleanProperty.create("lever_4")};

	private final Map<Direction, VoxelShape> shapes = FacingShapes.of(1, 0, 4, 15, 15, 12);

	public LeverFrameBlock(Properties properties) {
		super(properties);
		BlockState state = this.defaultBlockState().setValue(FACING, Direction.NORTH);
		for (BooleanProperty lever : LEVERS) {
			state = state.setValue(lever, false);
		}
		this.registerDefaultState(state);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
		builder.add(LEVERS);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return this.shapes.get(state.getValue(FACING));
	}

	/** Which lever (0 to 3, left to right from the front) a click at {@code hit} is nearest. */
	public static int leverAt(BlockState state, BlockPos pos, Vec3 hit) {
		double x = BlockLocal.modelX(state.getValue(FACING), pos, hit);
		int lever = (int) Math.round(1.5 - (x - 8.0) / 3.5);
		return Math.max(0, Math.min(COUNT - 1, lever));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!level.isClientSide()) {
			pull(level, pos, state, leverAt(state, pos, hitResult.getLocation()), player);
		}
		return InteractionResult.SUCCESS;
	}

	/** Throws a lever over and works whatever it is linked to; player may be null. Public for the in-game test. */
	public static void pull(Level level, BlockPos pos, BlockState state, int lever, Player player) {
		boolean pulled = !state.getValue(LEVERS[lever]);
		level.setBlock(pos, state.setValue(LEVERS[lever], pulled), Block.UPDATE_ALL);
		level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
				SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.0F, pulled ? 0.8F : 0.65F);
		LeverLinks.work(level, pos, lever, pulled, player);
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
			this.removed(state, serverLevel, pos);
		}
		super.onRemove(state, level, pos, newState, movedByPiston);
	}

	/** The block has gone (replaced by another block, not just a new state of this one). */
	private void removed(BlockState state, ServerLevel level, BlockPos pos) {
		LeverLinks.forget(level, pos);
	}
}
