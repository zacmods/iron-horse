package com.zacmods.ironhorse.train;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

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
	public static final int PAGE_COUNT = 55;
	/** Player tag marking that they've had their copy. */
	private static final String GIVEN_TAG = "zacs_ironhorse.guide_given";

	private GuideBook() {
	}

	public static ItemStack create() {
		List<Filterable<Component>> pages = new ArrayList<>();
		for (int i = 1; i <= PAGE_COUNT; i++) {
			pages.add(Filterable.passThrough(Component.translatable("book.zacs_ironhorse.guide." + i)));
		}
		ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
		book.set(DataComponents.WRITTEN_BOOK_CONTENT,
				new WrittenBookContent(Filterable.passThrough(TITLE), AUTHOR, 0, pages, true));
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

	public static void init() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> giveIfNew(handler.player));
	}
}
