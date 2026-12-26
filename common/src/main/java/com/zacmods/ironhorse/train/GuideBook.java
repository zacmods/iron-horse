package com.zacmods.ironhorse.train;


import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Iron Horse Railway Guide: a written book explaining every piece of the mod. Each player
 * gets one the first time they join a world with the mod; another copy is crafted from a book
 * and a rail. Its pages are translation keys, so the text comes from the language file and
 * stays up to date when the mod is.
 */
public final class GuideBook {
	public static final String TITLE = "Iron Horse Railway Guide";
	public static final String AUTHOR = "Iron Horse";
	/** Set by tools/assetgen/guide.py, which lays the text out into pages. */
	public static final int PAGE_COUNT = 62;
	/** Player tag marking that they've had their copy. */
	private static final String GIVEN_TAG = "zacs_ironhorse.guide_given";

	private GuideBook() {
	}

	public static ItemStack create() {
		// 1.20.1 keeps a written book's contents in its NBT, each page as a JSON text component.
		// The pages are translatable, so each player reads them in their own language.
		ListTag pages = new ListTag();
		for (int i = 1; i <= PAGE_COUNT; i++) {
			pages.add(StringTag.valueOf(Component.Serializer.toJson(Component.translatable("book.zacs_ironhorse.guide." + i))));
		}
		ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
		CompoundTag tag = book.getOrCreateTag();
		tag.putString("title", TITLE);
		tag.putString("author", AUTHOR);
		tag.putInt("generation", 0);
		tag.put("pages", pages);
		tag.putBoolean("resolved", true);
		return book;
	}

	/** Gives the player their guide if they've never had one. Returns true if it did. */
	public static boolean giveIfNew(ServerPlayer player) {
		if (!player.addTag(GIVEN_TAG)) {
			return false;
		}
		ItemStack book = create();
		if (!player.getInventory().add(book)) {
			// Inventory full: leave it at their feet.
			player.level().addFreshEntity(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), book));
		}
		player.sendSystemMessage(Component.translatable("message.zacs_ironhorse.guide_given").withStyle(ChatFormatting.GOLD));
		return true;
	}
}
