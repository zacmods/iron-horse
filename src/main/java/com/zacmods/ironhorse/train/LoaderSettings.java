package com.zacmods.ironhorse.train;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;

import com.zacmods.ironhorse.registry.ModAttachments;

/**
 * Settings for goods loaders and unloaders, kept in the chunk (saved with the world): which item
 * the chute moves (or everything), and whether an automatic train waits until the wagon under it
 * is full (loader) or empty (unloader). A filtered chute shows its item above the gantry with a
 * vanilla item display.
 */
public final class LoaderSettings {
	public static final String TAG = "zacs_ironhorse.loader_filter";

	/** A chute's settings. {@code filter} is null when it moves everything. */
	public record Settings(Item filter, boolean hold) {
		public static final Settings DEFAULT = new Settings(null, false);

		public boolean accepts(ItemStack stack) {
			return this.filter == null || stack.is(this.filter);
		}

		String encode() {
			String id = this.filter == null ? "" : BuiltInRegistries.ITEM.getKey(this.filter).toString();
			return id + "|" + (this.hold ? "1" : "0");
		}

		static Settings decode(String raw) {
			int bar = raw.indexOf('|');
			String id = bar < 0 ? raw : raw.substring(0, bar);
			boolean hold = bar >= 0 && raw.substring(bar + 1).equals("1");
			Item item = null;
			if (!id.isEmpty()) {
				Identifier key = Identifier.tryParse(id);
				item = key == null ? null : BuiltInRegistries.ITEM.getValue(key);
				if (item == Items.AIR) {
					item = null;
				}
			}
			return new Settings(item, hold);
		}
	}

	private LoaderSettings() {
	}

	private static AttachmentTarget chunk(Level level, BlockPos pos) {
		LevelChunk chunk = level.getChunkAt(pos);
		return (AttachmentTarget) (Object) chunk;
	}

	private static String key(BlockPos pos) {
		return Long.toString(pos.asLong());
	}

	public static Settings get(Level level, BlockPos pos) {
		Map<String, String> all = chunk(level, pos).getAttached(ModAttachments.LOADER_SETTINGS);
		String raw = all == null ? null : all.get(key(pos));
		return raw == null ? Settings.DEFAULT : Settings.decode(raw);
	}

	public static void set(ServerLevel level, BlockPos pos, Settings settings) {
		AttachmentTarget chunk = chunk(level, pos);
		Map<String, String> all = chunk.getAttached(ModAttachments.LOADER_SETTINGS);
		Map<String, String> next = all == null ? new HashMap<>() : new HashMap<>(all);
		if (settings.equals(Settings.DEFAULT)) {
			next.remove(key(pos));
		} else {
			next.put(key(pos), settings.encode());
		}
		if (next.isEmpty()) {
			chunk.removeAttached(ModAttachments.LOADER_SETTINGS);
		} else {
			chunk.setAttached(ModAttachments.LOADER_SETTINGS, Map.copyOf(next));
		}
		level.getChunkAt(pos).markUnsaved();
		show(level, pos, settings);
	}

	/** The loader has gone: forget its settings and take its item display down. */
	public static void forget(ServerLevel level, BlockPos pos) {
		set(level, pos, Settings.DEFAULT);
	}

	private static AABB displayBox(BlockPos pos) {
		return new AABB(pos).inflate(0.2).expandTowards(0, 2.2, 0);
	}

	/** Whether the gantry is showing a filter item (for the in-game test). */
	public static int displayCount(Level level, BlockPos pos) {
		return level.getEntitiesOfClass(Display.ItemDisplay.class, displayBox(pos), e -> e.entityTags().contains(TAG)).size();
	}

	private static void show(ServerLevel level, BlockPos pos, Settings settings) {
		for (Entity old : level.getEntitiesOfClass(Display.ItemDisplay.class, displayBox(pos), e -> e.entityTags().contains(TAG))) {
			old.discard();
		}
		if (settings.filter() == null) {
			return;
		}
		String id = BuiltInRegistries.ITEM.getKey(settings.filter()).toString();
		var server = level.getServer();
		String command = String.format(Locale.ROOT,
				"summon minecraft:item_display %.3f %.3f %.3f {Tags:[\"%s\"],billboard:\"vertical\",item:{id:\"%s\",count:1},"
						+ "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.55f,0.55f,0.55f]}}",
				pos.getX() + 0.5, pos.getY() + 2.3, pos.getZ() + 0.5, TAG, id);
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level).withSuppressedOutput(), command);
	}
}
