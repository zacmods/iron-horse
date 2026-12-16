package com.zacmods.ironhorse.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** Where on a facing block the player clicked, in the block's own model coordinates. */
public final class BlockLocal {
	private BlockLocal() {
	}

	/**
	 * The model X (0 to 16) of a point on a block whose model faces north and is turned to
	 * {@code facing}. Seen from the front, higher X is on the left.
	 */
	public static double modelX(Direction facing, BlockPos pos, Vec3 hit) {
		double wx = hit.x - pos.getX() - 0.5;
		double wz = hit.z - pos.getZ() - 0.5;
		double cx = switch (facing) {
			case EAST -> wz;
			case SOUTH -> -wx;
			case WEST -> -wz;
			default -> wx;
		};
		return 8.0 + cx * 16.0;
	}
}
