package com.zacmods.ironhorse.train;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;


import com.zacmods.ironhorse.block.StationNameSignBlock;
import com.zacmods.ironhorse.registry.ModAttachments;
import com.zacmods.ironhorse.registry.ModBlocks;

/**
 * Station names, as shown on station name signs. The name is kept in the sign's chunk (saved
 * with the world) and shown on both faces of the board by vanilla text display entities, so
 * no custom renderer is needed. If the mod is removed, those text displays stay where they
 * were; {@code /kill @e[type=text_display,tag=zacs_ironhorse.sign_text]} clears them.
 */
public final class StationNames {
	public static final String TAG = "zacs_ironhorse.sign_text";
	public static final String DEFAULT = "STATION";
	public static final int MAX_LENGTH = 20;
	/** How far the ticket office looks for a station name sign. */
	public static final int TICKET_RANGE = 48;

	private StationNames() {
	}

	private static LevelChunk chunk(Level level, BlockPos pos) {
		return level.getChunkAt(pos);
	}

	private static String key(BlockPos pos) {
		return Long.toString(pos.asLong());
	}

	/** Letters, digits, spaces and simple punctuation only; never empty. */
	public static String clean(String raw) {
		StringBuilder out = new StringBuilder();
		for (char c : raw.trim().toCharArray()) {
			if (out.length() >= MAX_LENGTH) {
				break;
			}
			if (Character.isLetterOrDigit(c) || " -'&.,!()".indexOf(c) >= 0) {
				out.append(c);
			}
		}
		String name = out.toString().trim();
		return name.isEmpty() ? DEFAULT : name;
	}

	/** The name on the sign at this position (DEFAULT if it has none). */
	public static String nameAt(Level level, BlockPos pos) {
		Map<String, String> all = ModAttachments.STATION_NAMES.get(chunk(level, pos));
		return all == null ? DEFAULT : all.getOrDefault(key(pos), DEFAULT);
	}

	/** Names the sign and puts its board text up again. */
	public static void setName(ServerLevel level, BlockPos pos, String raw) {
		String name = clean(raw);
		LevelChunk chunk = chunk(level, pos);
		Map<String, String> all = ModAttachments.STATION_NAMES.get(chunk);
		Map<String, String> next = all == null ? new HashMap<>() : new HashMap<>(all);
		next.put(key(pos), name);
		ModAttachments.STATION_NAMES.set(chunk, Map.copyOf(next));
		level.getChunkAt(pos).setUnsaved(true);
		show(level, pos);
	}

	/** The sign has gone: forget its name and take its text down. */
	public static void forget(ServerLevel level, BlockPos pos) {
		LevelChunk chunk = chunk(level, pos);
		Map<String, String> all = ModAttachments.STATION_NAMES.get(chunk);
		if (all != null && all.containsKey(key(pos))) {
			Map<String, String> next = new HashMap<>(all);
			next.remove(key(pos));
			if (next.isEmpty()) {
				ModAttachments.STATION_NAMES.remove(chunk);
			} else {
				ModAttachments.STATION_NAMES.set(chunk, Map.copyOf(next));
			}
			level.getChunkAt(pos).setUnsaved(true);
		}
		clearText(level, pos);
	}

	private static AABB textBox(BlockPos pos) {
		return new AABB(pos).inflate(0.2).expandTowards(0, 1.2, 0);
	}

	/** How many text displays the sign at this position has up (2 when it's showing its name). */
	public static int textCount(Level level, BlockPos pos) {
		return level.getEntitiesOfClass(Display.TextDisplay.class, textBox(pos), e -> e.getTags().contains(TAG)).size();
	}

	private static void clearText(ServerLevel level, BlockPos pos) {
		for (Entity text : level.getEntitiesOfClass(Display.TextDisplay.class, textBox(pos), e -> e.getTags().contains(TAG))) {
			text.discard();
		}
	}

	/** Puts the name on both faces of the board. */
	public static void show(ServerLevel level, BlockPos pos) {
		clearText(level, pos);
		BlockState state = level.getBlockState(pos);
		if (!state.is(ModBlocks.STATION_NAME_SIGN)) {
			return;
		}
		Direction front = state.getValue(StationNameSignBlock.FACING);
		String name = nameAt(level, pos);
		// One text pixel is 1/40 of a block at scale 1; bold characters are about 7 pixels wide.
		// The board face is 2.75 blocks across inside its border; keep a margin.
		float scale = (float) Math.min(1.9, 2.4 / (name.length() * 7 / 40.0));
		double textHeight = 8 / 40.0 * scale;
		double y = pos.getY() + 22.0 / 16.0 - textHeight / 2.0;
		var server = level.getServer();
		var source = server.createCommandSourceStack().withLevel(level).withSuppressedOutput();
		String safe = name.replace("\\", "").replace("\"", "");
		// On 1.21.1 a text display's text is a JSON string inside single quotes, and its alignment
		// must be given: 1.21.1 logs an error for a text display without one.
		String quoted = safe.replace("'", "\\'");
		for (Direction face : new Direction[] {front, front.getOpposite()}) {
			double x = pos.getX() + 0.5 + face.getStepX() * 0.058;
			double z = pos.getZ() + 0.5 + face.getStepZ() * 0.058;
			String command = String.format(Locale.ROOT,
					"summon minecraft:text_display %.4f %.4f %.4f {Tags:[\"%s\"],Rotation:[%.1ff,0f],text:'{\"text\":\"%s\",\"color\":\"white\",\"bold\":true}',"
							+ "background:0,line_width:400,alignment:\"center\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[%.3ff,%.3ff,%.3ff]}}",
					x, y, z, TAG, face.toYRot(), quoted, scale, scale, scale);
			server.getCommands().performPrefixedCommand(source, command);
		}
	}

	/** The name on the nearest station name sign within TICKET_RANGE blocks, or null if there is none. */
	public static String nearest(Level level, BlockPos from) {
		return nearest(level, from, TICKET_RANGE);
	}

	/** How far ahead a driver's HUD looks for the next station. */
	public static final int NEXT_STATION_RANGE = 256;
	/** Signs nearer than this along the line are the station you're at, not the next one. */
	private static final double PASSED_DISTANCE = 8.0;

	/**
	 * The name on the nearest station name sign ahead of {@code from} in the direction
	 * ({@code ux}, {@code uz}) (a unit vector), within NEXT_STATION_RANGE blocks, or null. Only
	 * loaded land is searched. The line isn't followed: "ahead" means within a wide cone in front,
	 * which suits most lines but can pick a station on another line round a sharp curve.
	 */
	public static String ahead(Level level, BlockPos from, double ux, double uz) {
		String best = null;
		double bestDistance = (double) NEXT_STATION_RANGE * NEXT_STATION_RANGE;
		int reach = (NEXT_STATION_RANGE >> 4) + 1;
		int cx = from.getX() >> 4;
		int cz = from.getZ() >> 4;
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				if (!level.hasChunk(cx + dx, cz + dz)) {
					continue;
				}
				Map<String, String> all = ModAttachments.STATION_NAMES.get(level.getChunk(cx + dx, cz + dz));
				if (all == null) {
					continue;
				}
				for (Map.Entry<String, String> entry : all.entrySet()) {
					BlockPos sign = BlockPos.of(Long.parseLong(entry.getKey()));
					double rx = sign.getX() + 0.5 - (from.getX() + 0.5);
					double rz = sign.getZ() + 0.5 - (from.getZ() + 0.5);
					double along = rx * ux + rz * uz;
					double lateral = Math.abs(rx * -uz + rz * ux);
					if (along < PASSED_DISTANCE || lateral > along + 16.0) {
						continue;
					}
					double distance = sign.distSqr(from);
					if (distance < bestDistance) {
						bestDistance = distance;
						best = entry.getValue();
					}
				}
			}
		}
		return best;
	}

	/** The name on the nearest station name sign within {@code range} blocks, or null if there is none. */
	public static String nearest(Level level, BlockPos from, int range) {
		String best = null;
		double bestDistance = (double) range * range;
		int reach = (range >> 4) + 1;
		int cx = from.getX() >> 4;
		int cz = from.getZ() >> 4;
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				if (!level.hasChunk(cx + dx, cz + dz)) {
					continue;
				}
				LevelChunk chunk = level.getChunk(cx + dx, cz + dz);
				Map<String, String> all = ModAttachments.STATION_NAMES.get(chunk);
				if (all == null) {
					continue;
				}
				for (Map.Entry<String, String> entry : all.entrySet()) {
					BlockPos sign = BlockPos.of(Long.parseLong(entry.getKey()));
					double distance = sign.distSqr(from);
					if (distance <= bestDistance) {
						bestDistance = distance;
						best = entry.getValue();
					}
				}
			}
		}
		return best;
	}
}
