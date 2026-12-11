package com.zacmods.ironhorse.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.zacmods.ironhorse.registry.ModSounds;

/**
 * Railroad crossing signal. Give it a redstone signal (a detector rail works well)
 * and its two red lamps flash alternately while the bell rings.
 */
public class CrossingSignalBlock extends Block {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	/** Which lamp is lit while flashing: false = left, true = right. */
	public static final BooleanProperty FLASH = BooleanProperty.create("flash");

	private static final int FLASH_TICKS = 10;
	private static final int UPDATE_CLIENTS = 2;

	private static final VoxelShape SHAPE = Shapes.or(
			Block.box(6.5, 0.0, 6.5, 9.5, 16.0, 9.5),
			Block.box(1.0, 5.0, 5.5, 15.0, 10.0, 10.5),
			Block.box(0.0, 11.0, 7.0, 16.0, 16.0, 9.0)
	);

	public CrossingSignalBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState()
				.setValue(FACING, Direction.NORTH)
				.setValue(POWERED, false)
				.setValue(FLASH, false));
	}

	public static int lightLevel(BlockState state) {
		return state.getValue(POWERED) ? 9 : 0;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, POWERED, FLASH);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		boolean powered = context.getLevel().hasNeighborSignal(context.getClickedPos());
		return this.defaultBlockState()
				.setValue(FACING, context.getHorizontalDirection().getOpposite())
				.setValue(POWERED, powered);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!oldState.is(state.getBlock()) && state.getValue(POWERED)) {
			level.scheduleTick(pos, this, 1);
		}
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
		if (level.isClientSide()) {
			return;
		}
		boolean powered = level.hasNeighborSignal(pos);
		if (powered != state.getValue(POWERED)) {
			level.setBlock(pos, state.setValue(POWERED, powered).setValue(FLASH, false), UPDATE_CLIENTS);
			if (powered) {
				level.scheduleTick(pos, this, 1);
			}
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!state.getValue(POWERED)) {
			return;
		}
		boolean flash = !state.getValue(FLASH);
		level.setBlock(pos, state.setValue(FLASH, flash), UPDATE_CLIENTS);
		level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
				ModSounds.CROSSING_BELL, SoundSource.BLOCKS, 1.0F, flash ? 1.0F : 0.97F);
		level.scheduleTick(pos, this, FLASH_TICKS);
	}
}
