package com.zacmods.ironhorse.block;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import com.zacmods.ironhorse.entity.LocomotiveEntity;
import com.zacmods.ironhorse.train.Couplings;

/**
 * A turntable. Lay a straight rail on top of it. Right-click it (or give it a redstone pulse)
 * and it turns the rail a quarter turn clockwise, with any stopped, uncoupled engine or cart
 * standing on it; sneak-click to turn it the other way. Turn an engine twice to send it back
 * the way it came, or once to switch it onto a line at right angles.
 */
public class TurntableBlock extends Block {
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	public TurntableBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState().setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(POWERED);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return this.defaultBlockState().setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		if (!level.isClientSide()) {
			String problem = turn(level, pos, !player.isShiftKeyDown());
			if (problem != null) {
				player.sendOverlayMessage(Component.translatable(problem).withStyle(ChatFormatting.YELLOW));
			}
		}
		return InteractionResult.SUCCESS;
	}

	/** Turns on the rising edge of a redstone signal. */
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
		if (level.isClientSide()) {
			return;
		}
		boolean powered = level.hasNeighborSignal(pos);
		if (powered != state.getValue(POWERED)) {
			level.setBlock(pos, state.setValue(POWERED, powered), UPDATE_CLIENTS);
			if (powered) {
				turn(level, pos, true);
			}
		}
	}

	/**
	 * Turns the rail on top, and what stands on it, a quarter turn. Returns null if it turned,
	 * otherwise the translation key of the reason it didn't.
	 */
	public static String turn(Level level, BlockPos pos, boolean clockwise) {
		BlockPos railPos = pos.above();
		BlockState rail = level.getBlockState(railPos);
		if (!(rail.getBlock() instanceof BaseRailBlock railBlock)) {
			return "message.zacs_ironhorse.turntable_no_rail";
		}
		Property<RailShape> shapeProperty = railBlock.getShapeProperty();
		RailShape shape = rail.getValue(shapeProperty);
		RailShape turned;
		if (shape == RailShape.NORTH_SOUTH) {
			turned = RailShape.EAST_WEST;
		} else if (shape == RailShape.EAST_WEST) {
			turned = RailShape.NORTH_SOUTH;
		} else {
			return "message.zacs_ironhorse.turntable_no_rail";
		}
		List<AbstractMinecart> carts = level.getEntitiesOfClass(AbstractMinecart.class, new AABB(railPos), AbstractMinecart::isAlive);
		for (AbstractMinecart cart : carts) {
			Vec3 v = cart.getDeltaMovement();
			if (v.x * v.x + v.z * v.z > 0.01 * 0.01) {
				return "message.zacs_ironhorse.turntable_moving";
			}
			if (Couplings.leaderOf(cart) != null || Couplings.followerOf(cart) != null) {
				return "message.zacs_ironhorse.turntable_coupled";
			}
		}
		// Without neighbour updates, so the rails around don't pull it back into line.
		level.setBlock(railPos, rail.setValue(shapeProperty, turned), UPDATE_CLIENTS);
		for (AbstractMinecart cart : carts) {
			cart.setPos(railPos.getX() + 0.5, cart.getY(), railPos.getZ() + 0.5);
			cart.setDeltaMovement(Vec3.ZERO);
			if (cart instanceof LocomotiveEntity engine) {
				engine.rotateQuarter(clockwise);
			} else {
				cart.setYRot(cart.getYRot() + (clockwise ? 90.0F : -90.0F));
			}
		}
		level.playSound(null, railPos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.6F, 0.6F);
		level.playSound(null, railPos, SoundEvents.CHAIN.placeSound().orElseThrow().value(), SoundSource.BLOCKS, 0.8F, 0.7F);
		return null;
	}
}
