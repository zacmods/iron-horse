package com.zacmods.ironhorse.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A purely decorative block that turns to face a direction when placed: benches,
 * lamps, clocks, platform edges and the like.
 */
public class DecorativeFacingBlock extends Block {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

	private final Map<Direction, VoxelShape> shapes;
	private final boolean faceWherePlayerLooks;

	/**
	 * @param shapes               collision shape for each facing (see {@link FacingShapes})
	 * @param faceWherePlayerLooks true to face the way the player looks (platform edges point at
	 *                             the track), false to face back toward the player
	 */
	public DecorativeFacingBlock(Properties properties, Map<Direction, VoxelShape> shapes, boolean faceWherePlayerLooks) {
		super(properties);
		this.shapes = shapes;
		this.faceWherePlayerLooks = faceWherePlayerLooks;
		this.registerDefaultState(this.defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction look = context.getHorizontalDirection();
		return this.defaultBlockState().setValue(FACING, this.faceWherePlayerLooks ? look : look.getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return this.shapes.get(state.getValue(FACING));
	}
}
