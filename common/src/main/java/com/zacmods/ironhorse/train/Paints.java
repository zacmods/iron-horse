package com.zacmods.ironhorse.train;

import java.util.List;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Dyes for repainting engines and coaches, in vanilla's dye order. */
public final class Paints {
	/** White, orange, ... black (vanilla's order). Index i is paint i + 1; paint 0 is the original livery. */
	public static final List<Item> DYES = List.of(
			Items.WHITE_DYE, Items.ORANGE_DYE, Items.MAGENTA_DYE, Items.LIGHT_BLUE_DYE,
			Items.YELLOW_DYE, Items.LIME_DYE, Items.PINK_DYE, Items.GRAY_DYE,
			Items.LIGHT_GRAY_DYE, Items.CYAN_DYE, Items.PURPLE_DYE, Items.BLUE_DYE,
			Items.BROWN_DYE, Items.GREEN_DYE, Items.RED_DYE, Items.BLACK_DYE);

	private Paints() {
	}

	/** The paint a dye gives (1 to 16), or 0 if the stack isn't a dye. */
	public static int paintFor(ItemStack stack) {
		for (int i = 0; i < DYES.size(); i++) {
			if (stack.is(DYES.get(i))) {
				return i + 1;
			}
		}
		return 0;
	}
}
