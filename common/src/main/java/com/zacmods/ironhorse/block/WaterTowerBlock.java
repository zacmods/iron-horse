package com.zacmods.ironhorse.block;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.zacmods.ironhorse.entity.LocomotiveEntity;
import com.zacmods.ironhorse.train.FreightActivity;

/**
 * A water tower, two blocks high with its tank on top and a spout swung out over the track.
 * Place it beside the line, looking at the track. When a steam engine stops under the spout,
 * water pours into it for a few seconds; an automatic train waits until it has finished.
 */
public class WaterTowerBlock extends Block {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

	private static final int INTERVAL = 5;
	/** How long an engine takes water. */
	private static final int WATERING_TICKS = 80;
	private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

	/** When each engine started taking water here (server thread only). */
	private static final Map<LocomotiveEntity, Long> WATERING_SINCE = new WeakHashMap<>();

	public WaterTowerBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, HALF);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		Level level = context.getLevel();
		if (pos.getY() >= level.getMaxY() || !level.getBlockState(pos.above()).canBeReplaced(context)) {
			return null;
		}
		// The spout swings out over the track the player is looking at.
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection());
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), UPDATE_ALL);
	}

	/**
	 * In creative, breaking the top half would otherwise knock the bottom half out with a drop;
	 * clear it quietly first, as vanilla does for doors. (Only the bottom half has a loot drop.)
	 */
	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide() && player.isCreative() && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
			BlockPos below = pos.below();
			BlockState lower = level.getBlockState(below);
			if (lower.is(this) && lower.getValue(HALF) == DoubleBlockHalf.LOWER) {
				level.setBlock(below, Blocks.AIR.defaultBlockState(), UPDATE_ALL | UPDATE_SUPPRESS_DROPS);
				level.levelEvent(player, 2001, below, Block.getId(lower));
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	/** One half goes when the other does. */
	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
			Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		DoubleBlockHalf half = state.getValue(HALF);
		boolean towardsOther = half == DoubleBlockHalf.LOWER ? direction == Direction.UP : direction == Direction.DOWN;
		if (towardsOther && !(neighbor.is(this) && neighbor.getValue(HALF) != half)) {
			return Blocks.AIR.defaultBlockState();
		}
		return state;
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!level.isClientSide() && state.getValue(HALF) == DoubleBlockHalf.LOWER) {
			level.scheduleTick(pos, this, INTERVAL);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (state.getValue(HALF) != DoubleBlockHalf.LOWER) {
			return;
		}
		level.scheduleTick(pos, this, INTERVAL);
		Direction facing = state.getValue(FACING);
		LocomotiveEntity engine = GoodsTransferBlock.stoppedUnder(level, pos.relative(facing), facing, LocomotiveEntity.class,
				e -> e.getKind() == LocomotiveEntity.Kind.STEAM);
		if (engine == null) {
			return;
		}
		long now = level.getGameTime();
		Long since = WATERING_SINCE.get(engine);
		if (since == null || now - since > WATERING_TICKS + 200) {
			// A fresh stop: start taking water.
			since = now;
			WATERING_SINCE.put(engine, since);
			level.playSound(null, engine.getX(), engine.getY() + 1.5, engine.getZ(), SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 0.7F);
		}
		if (now - since <= WATERING_TICKS) {
			FreightActivity.markWorked(engine, now);
			double sx = pos.getX() + 0.5 + facing.getStepX() * 0.7;
			double sz = pos.getZ() + 0.5 + facing.getStepZ() * 0.7;
			level.sendParticles(ParticleTypes.FALLING_WATER, sx, pos.getY() + 1.75, sz, 6, 0.06, 0.05, 0.06, 0.0);
			level.sendParticles(ParticleTypes.SPLASH, sx, pos.getY() + 1.2, sz, 3, 0.1, 0.02, 0.1, 0.05);
		}
	}

	/** True while a steam engine is taking water here (for the in-game test). */
	public static boolean isWatering(LocomotiveEntity engine, long gameTime) {
		Long since = WATERING_SINCE.get(engine);
		return since != null && gameTime - since <= WATERING_TICKS;
	}
}
