package com.zacmods.ironhorse.block;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The stone face of a tunnel mouth: an arch three blocks wide and three high. Place it in the
 * block just above the rail, where a tunnel begins, facing out of the tunnel; build the hillside
 * around and behind it. Trains, and their riders, pass straight through it: it has no collision.
 */
public class TunnelPortalBlock extends DecorativeFacingBlock {
	public TunnelPortalBlock(Properties properties, Map<Direction, VoxelShape> shapes) {
		super(properties, shapes, false);
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.empty();
	}
}
