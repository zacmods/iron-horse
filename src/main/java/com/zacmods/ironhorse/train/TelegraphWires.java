package com.zacmods.ironhorse.train;

import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import com.zacmods.ironhorse.block.TelegraphPoleTopBlock;
import com.zacmods.ironhorse.registry.ModBlocks;

/**
 * Strings telegraph wires between pole tops. A pole top is wired to the nearest pole top ahead
 * of it along its line (the +X or +Z way), up to {@link #REACH} blocks on and {@link #CLIMB}
 * blocks up or down. The wires are vanilla block display entities kept in the first pole's
 * block: three sagging segments, each carrying all four wires. If the mod is removed they just
 * disappear.
 */
public final class TelegraphWires {
	public static final String TAG = "zacs_ironhorse.wire";
	public static final int REACH = 12;
	public static final int CLIMB = 3;
	private static final int SEGMENTS = 3;

	private TelegraphWires() {
	}

	/** The nearest pole top on the same line from {@code from}, going the {@code sign} way along {@code axis}, or null. */
	public static BlockPos next(Level level, BlockPos from, Direction.Axis axis, int sign) {
		Direction step = axis == Direction.Axis.X ? (sign > 0 ? Direction.EAST : Direction.WEST) : (sign > 0 ? Direction.SOUTH : Direction.NORTH);
		for (int k = 1; k <= REACH; k++) {
			for (int climb = 0; climb <= CLIMB; climb++) {
				for (int dy : climb == 0 ? new int[] {0} : new int[] {climb, -climb}) {
					BlockPos at = from.relative(step, k).above(dy);
					BlockState state = level.getBlockState(at);
					if (state.is(ModBlocks.TELEGRAPH_POLE_TOP) && state.getValue(TelegraphPoleTopBlock.AXIS) == axis) {
						return at;
					}
				}
			}
		}
		return null;
	}

	public static void onPlaced(ServerLevel level, BlockPos pos, Direction.Axis axis) {
		relink(level, pos);
		BlockPos behind = next(level, pos, axis, -1);
		if (behind != null) {
			relink(level, behind);
		}
	}

	public static void onRemoved(ServerLevel level, BlockPos pos, Direction.Axis axis) {
		unwire(level, pos);
		BlockPos behind = next(level, pos, axis, -1);
		if (behind != null) {
			relink(level, behind);
		}
	}

	/** Takes down the wires starting at this pole and strings them again to whichever pole is next now. */
	public static void relink(ServerLevel level, BlockPos pole) {
		unwire(level, pole);
		BlockState state = level.getBlockState(pole);
		if (!state.is(ModBlocks.TELEGRAPH_POLE_TOP)) {
			return;
		}
		Direction.Axis axis = state.getValue(TelegraphPoleTopBlock.AXIS);
		BlockPos to = next(level, pole, axis, 1);
		if (to != null) {
			string(level, pole, to, axis);
		}
	}

	/** How many wire segments start at this pole (0 or 3). */
	public static int count(Level level, BlockPos pole) {
		return level.getEntitiesOfClass(Display.BlockDisplay.class, new AABB(pole), e -> e.entityTags().contains(TAG)).size();
	}

	private static void unwire(ServerLevel level, BlockPos pole) {
		for (Entity wire : level.getEntitiesOfClass(Display.BlockDisplay.class, new AABB(pole), e -> e.entityTags().contains(TAG))) {
			wire.discard();
		}
	}

	private static void string(ServerLevel level, BlockPos from, BlockPos to, Direction.Axis axis) {
		// Relative to the entity, which stands in the middle of the first pole's block. The wire
		// model's Z (0 to 1) spans the crossarm; its X runs along each segment.
		double ox, oz;
		double[] across;
		if (axis == Direction.Axis.X) {
			ox = 0.0; oz = -0.5; across = new double[] {0, 0, 1};
		} else {
			// mapped to -X so the transform keeps its handedness and faces stay outward
			ox = 0.5; oz = 0.0; across = new double[] {-1, 0, 0};
		}
		double dx = to.getX() - from.getX();
		double dy = to.getY() - from.getY();
		double dz = to.getZ() - from.getZ();
		double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
		double sag = 0.06 + 0.015 * length;
		double top = 0.25; // insulator tops are three quarters of the way up the block
		double[][] points = new double[SEGMENTS + 1][];
		for (int i = 0; i <= SEGMENTS; i++) {
			double t = (double) i / SEGMENTS;
			points[i] = new double[] {ox + dx * t, top + dy * t - sag * 4 * t * (1 - t), oz + dz * t};
		}
		var server = level.getServer();
		var source = server.createCommandSourceStack().withLevel(level).withSuppressedOutput();
		for (int i = 0; i < SEGMENTS; i++) {
			double[] a = points[i];
			double[] b = points[i + 1];
			// Columns: along the segment, straight up, across the crossarm; then where it starts.
			double[] m = {
					b[0] - a[0], 0, across[0], a[0],
					b[1] - a[1], 1, across[1], a[1],
					b[2] - a[2], 0, across[2], a[2],
					0, 0, 0, 1};
			StringBuilder matrix = new StringBuilder();
			for (int k = 0; k < m.length; k++) {
				matrix.append(k == 0 ? "" : ",").append(String.format(Locale.ROOT, "%.5ff", m[k]));
			}
			String command = String.format(Locale.ROOT,
					"summon minecraft:block_display %.3f %.3f %.3f {Tags:[\"%s\"],block_state:{Name:\"zacs_ironhorse:telegraph_wires\"},transformation:[%s]}",
					from.getX() + 0.5, from.getY() + 0.5, from.getZ() + 0.5, TAG, matrix);
			server.getCommands().performPrefixedCommand(source, command);
		}
	}
}
