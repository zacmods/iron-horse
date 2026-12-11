package com.zacmods.ironhorse.block;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Builds the four rotations of a box drawn for a block that faces north, matching how
 * blockstate "y" rotations turn the model (north to east is 90 degrees clockwise).
 */
public final class FacingShapes {
	private FacingShapes() {
	}

	public static Map<Direction, VoxelShape> of(double x0, double y0, double z0, double x1, double y1, double z1) {
		Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
		shapes.put(Direction.NORTH, Block.box(x0, y0, z0, x1, y1, z1));
		shapes.put(Direction.EAST, Block.box(16 - z1, y0, x0, 16 - z0, y1, x1));
		shapes.put(Direction.SOUTH, Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0));
		shapes.put(Direction.WEST, Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0));
		return shapes;
	}
}
